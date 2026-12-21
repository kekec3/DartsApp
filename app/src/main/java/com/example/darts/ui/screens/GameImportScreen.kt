package com.example.darts.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.darts.ui.components.QrCameraScanner
import com.example.darts.ui.theme.AccentGreen
import com.example.darts.viewModel.GameImportViewModel
import com.example.darts.viewModel.ImportUiEvent
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameImportScreen(
    modifier: Modifier = Modifier,
    viewModel: GameImportViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val uiState by viewModel.uiState.collectAsState()

    var showScanner by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.processIncomingFileUri(context, it) }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showScanner = true
        } else {
            Toast.makeText(context, "Camera permission is required to scan QR codes", Toast.LENGTH_SHORT).show()
        }
    }

    // The view model is activity-scoped: drop the staged import and stop Nearby when the
    // screen is left, but keep them across a configuration change.
    DisposableEffect(viewModel) {
        onDispose {
            if (activity?.isChangingConfigurations != true) viewModel.clearImportSelection()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collectLatest { event ->
            when (event) {
                is ImportUiEvent.OnImportCompletedSuccess -> {
                    Toast.makeText(context, "Import successful", Toast.LENGTH_SHORT).show()
                    onBack()
                }

                is ImportUiEvent.ShowToast -> {
                    Toast.makeText(context, event.msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val hasData = uiState.parsedPayloadText != null

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {

        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            TopAppBar(
                title = {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Import Match Data",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                if (!hasData) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.65f)
                            .background(Color(0xFF0F0F0F), RoundedCornerShape(24.dp))
                            .border(1.dp, Color.DarkGray, RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = AccentGreen,
                                modifier = Modifier.size(56.dp)
                            )

                            Spacer(Modifier.height(16.dp))

                            Text(
                                "Scan or Import Match Data",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "Use QR or file to import .darts match history",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    val hasCameraPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasCameraPermission) {
                                        showScanner = true
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentGreen
                                )
                            ) {
                                Text("Scan QR", color = Color.Black)
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Card(
                        onClick = { filePickerLauncher.launch("*/*") },
                        colors = CardDefaults.cardColors(Color(0xFF1A1A1A)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.FileDownload,
                                contentDescription = null,
                                tint = AccentGreen
                            )

                            Spacer(Modifier.width(16.dp))

                            Column {
                                Text("Browse File", color = Color.White, fontWeight = FontWeight.Bold)
                                Text(".darts or JSON export", color = Color.Gray, fontSize = 12.sp)
                            }
                        }
                    }
                } else {

                    Text("Ready to Import", color = Color.White, fontWeight = FontWeight.Bold)

                    Spacer(Modifier.height(16.dp))

                    Card(
                        colors = CardDefaults.cardColors(Color(0xFF1A1A1A)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text(
                                uiState.selectedFileName ?: "QR Import",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                uiState.parsedPayloadText?.take(120) ?: "",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )

                            Spacer(Modifier.height(12.dp))

                            TextButton(onClick = { viewModel.clearImportSelection() }) {
                                Text("Reset", color = Color.Red)
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                if (uiState.isProcessing) {
                    CircularProgressIndicator(color = AccentGreen)
                    Spacer(Modifier.height(12.dp))
                }

                uiState.errorMessage?.let { message ->
                    Text(message, color = Color.Red)
                }

                Button(
                    onClick = { viewModel.executeImportConfirmation() },
                    enabled = hasData && !uiState.isProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentGreen,
                        disabledContainerColor = Color.DarkGray
                    )
                ) {
                    Text("CONFIRM IMPORT", color = Color.Black)
                }
            }
        }

        if (showScanner) {
            QrCameraScanner(
                onResult = { scannedToken ->
                    showScanner = false
                    viewModel.processQrCodeScanResult(context, scannedToken)
                },
                onClose = { showScanner = false }
            )
        }
    }
}
