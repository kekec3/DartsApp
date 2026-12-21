package com.example.darts.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.darts.db.entities.MomentType
import com.example.darts.ui.theme.AccentGreen
import com.example.darts.ui.theme.BlackPrimary
import com.example.darts.ui.theme.BlackSurface
import kotlinx.coroutines.delay
import java.io.File
import java.io.IOException

private const val TAG = "MomentScreen"

enum class MomentTab { PHOTO, AUDIO, EMOJI }

@Composable
fun MomentScreen(
    onMomentCaptured: (type: MomentType, value: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(MomentTab.PHOTO) }

    BackHandler(onBack = onClose)

    Column(
        modifier = modifier.fillMaxSize().background(BlackPrimary).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("CAPTURE MATCH MOMENT", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = Color(0xFF161B17),
            contentColor = AccentGreen,
            modifier = Modifier.padding(vertical = 16.dp).clip(RoundedCornerShape(8.dp))
        ) {
            Tab(selected = selectedTab == MomentTab.PHOTO, onClick = { selectedTab = MomentTab.PHOTO }, text = { Text("Photo") }, icon = { Icon(Icons.Default.CameraAlt, null) })
            Tab(selected = selectedTab == MomentTab.AUDIO, onClick = { selectedTab = MomentTab.AUDIO }, text = { Text("Audio") }, icon = { Icon(Icons.Default.Mic, null) })
            Tab(selected = selectedTab == MomentTab.EMOJI, onClick = { selectedTab = MomentTab.EMOJI }, text = { Text("Emoji") }, icon = { Icon(Icons.Default.EmojiEmotions, null) })
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AnimatedContent(targetState = selectedTab, transitionSpec = { fadeIn() togetherWith fadeOut() }) { targetTab ->
                when (targetTab) {
                    MomentTab.PHOTO -> PhotoCaptureView(onPhotoSaved = { path -> onMomentCaptured(MomentType.PHOTO, path) })
                    MomentTab.AUDIO -> AudioRecorderView(onAudioSaved = { path -> onMomentCaptured(MomentType.AUDIO, path) })
                    MomentTab.EMOJI -> EmojiSelectorView(onEmojiSelected = { emojiSymbol -> onMomentCaptured(MomentType.EMOJI, emojiSymbol) })
                }
            }
        }
    }
}

@Composable
fun PhotoCaptureView(onPhotoSaved: (String) -> Unit) {
    val context = LocalContext.current
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = bitmap

            val filename = "captured_at_${System.currentTimeMillis()}.jpg"
            try {
                context.openFileOutput(filename, Context.MODE_PRIVATE).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
                }
                onPhotoSaved(File(context.filesDir, filename).absolutePath)
            } catch (e: IOException) {
                Log.e(TAG, "Failed to write photo", e)
                Toast.makeText(context, "Failed to write photo file to disk", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Capture failed or cancelled", Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch()
        } else {
            Toast.makeText(context, "Camera permission is required", Toast.LENGTH_SHORT).show()
        }
    }

    val openCameraAction = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            cameraLauncher.launch()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(200.dp)
                .background(BlackSurface, RoundedCornerShape(16.dp))
                .border(2.dp, Color.DarkGray, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .clickable { openCameraAction() },
            contentAlignment = Alignment.Center
        ) {
            val bitmap = capturedBitmap
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Captured",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { openCameraAction() },
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
        ) {
            Text(
                text = if (capturedBitmap == null) "OPEN CAMERA" else "RETAKE",
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AudioRecorderView(onAudioSaved: (String) -> Unit) {
    val context = LocalContext.current
    var isRecording by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }

    // The active recorder and the file it writes to.
    var recorderInstance by remember { mutableStateOf<MediaRecorder?>(null) }
    var currentAudioFile by remember { mutableStateOf<File?>(null) }

    val startRecording = {
        val file = File(context.filesDir, "audio_${System.currentTimeMillis()}.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION") MediaRecorder()
        }
        try {
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorderInstance = recorder
            currentAudioFile = file
            isRecording = true
        } catch (e: Exception) {
            Log.e(TAG, "Could not start recording", e)
            recorder.release()
            file.delete()
            Toast.makeText(context, "Could not initialize hardware mic", Toast.LENGTH_SHORT).show()
        }
    }

    val stopRecording = { saveFile: Boolean ->
        val recorder = recorderInstance
        val file = currentAudioFile
        recorderInstance = null
        currentAudioFile = null
        isRecording = false

        if (recorder != null) {
            // stop() throws when nothing usable was recorded (e.g. stopped right after start).
            val stopped = try {
                recorder.stop()
                true
            } catch (e: RuntimeException) {
                Log.w(TAG, "Recording stopped without data", e)
                false
            } finally {
                recorder.release()
            }

            if (saveFile && stopped && file != null) {
                onAudioSaved(file.absolutePath)
                Toast.makeText(context, "Audio Saved!", Toast.LENGTH_SHORT).show()
            } else {
                file?.delete()
                if (saveFile) Toast.makeText(context, "Recording too short, not saved", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) startRecording() else Toast.makeText(context, "Mic permission denied", Toast.LENGTH_SHORT).show()
    }

    // Recordings stop automatically after 5 seconds.
    LaunchedEffect(isRecording) {
        if (isRecording) {
            seconds = 0
            while (seconds < 5) {
                delay(1000)
                seconds++
            }
            stopRecording(true)
        }
    }

    // Leaving the screen mid-recording discards the recording.
    DisposableEffect(Unit) {
        onDispose { stopRecording(false) }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (isRecording) "Recording... $seconds / 5s" else "Max 5s Recording",
            color = if (isRecording) Color.Red else Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(24.dp))
        FilledIconButton(
            onClick = {
                if (!isRecording) {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        startRecording()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                } else {
                    stopRecording(true)
                }
            },
            modifier = Modifier.size(80.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = if (isRecording) Color.Red else Color(0xFF1A1A1B)
            )
        ) {
            Icon(
                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
fun EmojiSelectorView(onEmojiSelected: (String) -> Unit) {
    val emojis = listOf("🎯", "🔥", "👑", "🥶", "😱", "🥳", "🤫", "😭", "🤷‍♂️", "🍻", "💩", "🦉")
    LazyVerticalGrid(GridCells.Fixed(4), modifier = Modifier.fillMaxWidth(0.85f)) {
        items(emojis) { emoji ->
            Box(modifier = Modifier.size(60.dp).clickable { onEmojiSelected(emoji) }, contentAlignment = Alignment.Center) {
                Text(emoji, fontSize = 28.sp)
            }
        }
    }
}