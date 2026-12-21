package com.example.darts.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.db.entities.Game
import com.example.darts.ui.theme.AccentGreen
import com.example.darts.utils.formatStoredDate
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlin.math.abs

// ── Marker colours, one per battle ───────────────────────────────────────────
private val markerHues = listOf(
    BitmapDescriptorFactory.HUE_RED,
    BitmapDescriptorFactory.HUE_BLUE,
    BitmapDescriptorFactory.HUE_GREEN,
    BitmapDescriptorFactory.HUE_YELLOW,
    BitmapDescriptorFactory.HUE_VIOLET,
    BitmapDescriptorFactory.HUE_ORANGE,
    BitmapDescriptorFactory.HUE_CYAN,
    BitmapDescriptorFactory.HUE_ROSE,
    BitmapDescriptorFactory.HUE_AZURE,
    BitmapDescriptorFactory.HUE_MAGENTA
)

private fun getHueForBattle(battleId: Int): Float = markerHues[abs(battleId) % markerHues.size]

/** Parses the stored "lat,lng" location; null when malformed or the 0,0 placeholder. */
private fun Game.toLatLngOrNull(): LatLng? {
    val parts = location.split(",")
    if (parts.size != 2) return null
    val lat = parts[0].trim().toDoubleOrNull() ?: return null
    val lng = parts[1].trim().toDoubleOrNull() ?: return null
    if (lat == 0.0 && lng == 0.0) return null
    return LatLng(lat, lng)
}

@Composable
fun MapScreen(
    games: List<Game>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val gamePoints = remember(games) {
        games.mapNotNull { game -> game.toLatLngOrNull()?.let { it to game } }
    }

    var selectedGame by remember { mutableStateOf<Game?>(null) }

    LaunchedEffect(gamePoints) {
        if (selectedGame == null && gamePoints.isNotEmpty()) {
            selectedGame = gamePoints.first().second
        }
    }

    // Initial camera position until the games are loaded.
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(44.8061, 20.4761), 12f)
    }

    // Move the camera to the first game as soon as the data is loaded.
    LaunchedEffect(gamePoints) {
        if (gamePoints.isNotEmpty()) {
            // The map may not be loaded yet; CameraUpdateFactory needs the SDK initialised.
            MapsInitializer.initialize(context)
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(gamePoints.first().first, 12f)
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                mapStyleOptions = MapStyleOptions(DARK_MAP_JSON)
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = true
            ),
            onMapClick = { selectedGame = null }
        ) {
            gamePoints.forEach { (point, game) ->
                key(game.idGame) {
                    Marker(
                        state = rememberUpdatedMarkerState(position = point),
                        title = "Game #${game.idGame}",
                        icon = BitmapDescriptorFactory.defaultMarker(getHueForBattle(game.idBattle)),
                        onClick = {
                            selectedGame = game
                            false
                        }
                    )
                }
            }
        }

        // Match Info Card Overlay
        selectedGame?.let { game ->
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 100.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E1E1E).copy(alpha = 0.9f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Game #${game.idGame}",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = formatStoredDate(game.date),
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Coords: ${game.location}",
                            color = AccentGreen,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = game.type,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private const val DARK_MAP_JSON = """
[
  { "elementType": "geometry", "stylers": [{ "color": "#242f3e" }] },
  { "elementType": "labels.text.stroke", "stylers": [{ "color": "#242f3e" }] },
  { "elementType": "labels.text.fill", "stylers": [{ "color": "#746855" }] },
  { "featureType": "administrative.locality", "elementType": "labels.text.fill", "stylers": [{ "color": "#d59563" }] },
  { "featureType": "poi", "elementType": "labels.text.fill", "stylers": [{ "color": "#d59563" }] },
  { "featureType": "poi.park", "elementType": "geometry", "stylers": [{ "color": "#263c3f" }] },
  { "featureType": "poi.park", "elementType": "labels.text.fill", "stylers": [{ "color": "#6b9a76" }] },
  { "featureType": "road", "elementType": "geometry", "stylers": [{ "color": "#38414e" }] },
  { "featureType": "road", "elementType": "geometry.stroke", "stylers": [{ "color": "#212a37" }] },
  { "featureType": "road", "elementType": "labels.text.fill", "stylers": [{ "color": "#9ca5b3" }] },
  { "featureType": "water", "elementType": "geometry", "stylers": [{ "color": "#17263c" }] },
  { "featureType": "water", "elementType": "labels.text.fill", "stylers": [{ "color": "#515c6d" }] }
]
"""