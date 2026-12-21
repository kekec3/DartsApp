package com.example.darts.network

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import java.nio.charset.StandardCharsets

/** Progress of a Nearby transfer, reported to the sharing and import view models. */
sealed interface NearbyStatus {
    /** Purely informational progress step. */
    data class Info(val message: String) : NearbyStatus

    /** The transfer cannot continue; the user has to retry. */
    data class Failed(val message: String) : NearbyStatus

    /** The other side disconnected. */
    data class Disconnected(val message: String) : NearbyStatus

    /** Receiver only: the complete payload arrived. */
    data class PayloadReceived(val payload: String) : NearbyStatus
}

class NearbyManager(context: Context) {
    // applicationContext: this manager is held by an activity-scoped ViewModel and
    // must not outlive-and-leak the Activity it was created from.
    private val connectionsClient = Nearby.getConnectionsClient(context.applicationContext)

    /** Sender: advertises under [token] and sends [payload] to whoever connects. */
    fun startAdvertising(token: String, payload: String, onStatus: (NearbyStatus) -> Unit) {
        // Only one advertising session can be active: tear down the previous one
        // (e.g. for a previously selected player) before starting a new one.
        connectionsClient.stopAdvertising()
        connectionsClient.stopAllEndpoints()

        val options = AdvertisingOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build()

        val lifecycleCallback = object : ConnectionLifecycleCallback() {
            override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
                connectionsClient.acceptConnection(endpointId, object : PayloadCallback() {
                    override fun onPayloadReceived(endpointId: String, payload: Payload) {}
                    override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
                })
            }

            override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
                if (result.status.isSuccess) {
                    val bytes = payload.toByteArray(StandardCharsets.UTF_8)
                    connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes))
                        .addOnFailureListener { e ->
                            onStatus(NearbyStatus.Failed("Sending failed: ${e.localizedMessage}"))
                        }
                    onStatus(NearbyStatus.Info("Connected! Sending match data..."))
                } else {
                    onStatus(NearbyStatus.Failed("Connection failed: ${result.status.statusMessage}"))
                }
            }

            override fun onDisconnected(endpointId: String) {
                onStatus(NearbyStatus.Disconnected("Receiver disconnected"))
            }
        }

        // The token is used as the endpoint name so discoverers can filter by it.
        connectionsClient.startAdvertising(token, SERVICE_ID, lifecycleCallback, options)
            .addOnSuccessListener { onStatus(NearbyStatus.Info("Advertising active with token: $token")) }
            .addOnFailureListener { e -> onStatus(NearbyStatus.Failed("Advertising failed: ${e.localizedMessage}")) }
    }

    /** Receiver: connects only to the endpoint whose name matches the scanned QR token. */
    fun startDiscovery(targetToken: String, onStatus: (NearbyStatus) -> Unit) {
        val discoveryOptions = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build()

        // Nearby allows only one discovery session per service id: a second
        // startDiscovery call is rejected with STATUS_ALREADY_DISCOVERED (8002).
        // Tearing down any previous session makes a re-scan safe.
        connectionsClient.stopDiscovery()

        // onEndpointFound can fire more than once for the same host; only request
        // the connection once, otherwise Nearby rejects the duplicate request.
        var requestedEndpointId: String? = null

        val connectionCallback = object : ConnectionLifecycleCallback() {
            override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
                connectionsClient.acceptConnection(endpointId, object : PayloadCallback() {
                    override fun onPayloadReceived(endpointId: String, payload: Payload) {
                        if (payload.type == Payload.Type.BYTES) {
                            payload.asBytes()?.let { bytes ->
                                onStatus(NearbyStatus.PayloadReceived(String(bytes, StandardCharsets.UTF_8)))
                            }
                        }
                    }

                    override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
                        when (update.status) {
                            PayloadTransferUpdate.Status.SUCCESS ->
                                onStatus(NearbyStatus.Info("Import complete!"))
                            PayloadTransferUpdate.Status.FAILURE,
                            PayloadTransferUpdate.Status.CANCELED ->
                                onStatus(NearbyStatus.Failed("Transfer did not complete"))
                        }
                    }
                })
            }

            override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
                if (result.status.isSuccess) {
                    onStatus(NearbyStatus.Info("Connected"))
                } else {
                    requestedEndpointId = null
                    onStatus(NearbyStatus.Failed("Connection denied"))
                }
            }

            override fun onDisconnected(endpointId: String) {
                requestedEndpointId = null
                onStatus(NearbyStatus.Disconnected("Sender disconnected"))
            }
        }

        val discoveryCallback = object : EndpointDiscoveryCallback() {
            override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
                if (info.endpointName != targetToken) {
                    onStatus(NearbyStatus.Info("Found another device (${info.endpointName}), ignoring..."))
                    return
                }
                if (requestedEndpointId != null) return
                requestedEndpointId = endpointId

                onStatus(NearbyStatus.Info("Found matching host! Requesting connection..."))

                // We found our target; no reason to keep the radio scanning.
                connectionsClient.stopDiscovery()

                connectionsClient.requestConnection(RECEIVER_NAME, endpointId, connectionCallback)
                    .addOnFailureListener { e ->
                        requestedEndpointId = null
                        onStatus(NearbyStatus.Failed("Connection request failed: ${e.localizedMessage}"))
                    }
            }

            override fun onEndpointLost(endpointId: String) {
                onStatus(NearbyStatus.Info("Host lost"))
            }
        }

        connectionsClient.startDiscovery(SERVICE_ID, discoveryCallback, discoveryOptions)
            .addOnSuccessListener { onStatus(NearbyStatus.Info("Searching for QR target...")) }
            .addOnFailureListener { e -> onStatus(NearbyStatus.Failed("Discovery failed: ${e.localizedMessage}")) }
    }

    fun stopAll() {
        connectionsClient.stopAdvertising()
        connectionsClient.stopDiscovery()
        connectionsClient.stopAllEndpoints()
    }

    private companion object {
        private const val SERVICE_ID = "com.example.darts.NEARBY_SERVICE"
        private const val RECEIVER_NAME = "ReceiverName"
    }
}
