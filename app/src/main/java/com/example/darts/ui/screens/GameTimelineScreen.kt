package com.example.darts.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.darts.db.entities.Moment
import com.example.darts.db.entities.MomentType
import com.example.darts.ui.theme.AccentGreen
import com.example.darts.ui.theme.BlackPrimary
import com.example.darts.utils.resolveMediaFile
import com.example.darts.utils.resolveMediaModel
import com.example.darts.viewModel.GameTimelineViewModel
import com.example.darts.viewModel.TurnSummary
import com.example.darts.viewModel.states.TimelineEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameTimelineScreen(
    gameId: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GameTimelineViewModel = hiltViewModel()
) {
    LaunchedEffect(gameId) { viewModel.setGameId(gameId) }
    val timeline by viewModel.timeline.collectAsState()

    Column(modifier = modifier.fillMaxSize().background(BlackPrimary)) {
        TopAppBar(
            title = { Text("GAME TIMELINE", fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = Color.White) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF111612))
        )

        if (timeline.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "No timeline events recorded", color = Color.Gray, fontSize = 16.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(timeline, key = { _, event -> event.key }) { index, event ->
                    TimelineNodeRow(
                        event = event,
                        currentAlignment = zigZagAlignment(index),
                        nextAlignment = if (index + 1 < timeline.size) zigZagAlignment(index + 1) else null
                    )
                }
            }
        }
    }
}

/** Horizontal position of the node at [index]: start, center, end, center, ... */
private fun zigZagAlignment(index: Int): Alignment.Horizontal = when (index % 4) {
    0 -> Alignment.Start
    2 -> Alignment.End
    else -> Alignment.CenterHorizontally
}

@Composable
fun TimelineNodeRow(
    event: TimelineEvent,
    currentAlignment: Alignment.Horizontal,
    nextAlignment: Alignment.Horizontal?
) {
    val context = LocalContext.current

    // Configurable height based on card type to prevent curved track breaks
    val containerHeight = remember(event) {
        if (event is TimelineEvent.Turn) 170.dp else 230.dp
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = when (currentAlignment) {
            Alignment.Start -> Alignment.CenterStart
            Alignment.End -> Alignment.CenterEnd
            else -> Alignment.Center
        }
    ) {
        // ── Curved Connection Path Layer ─────────────────────────────────────
        if (nextAlignment != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(containerHeight)
            ) {
                val startX = when (currentAlignment) {
                    Alignment.Start -> size.width * 0.16f
                    Alignment.End -> size.width * 0.84f
                    else -> size.width * 0.5f
                }
                val endX = when (nextAlignment) {
                    Alignment.Start -> size.width * 0.16f
                    Alignment.End -> size.width * 0.84f
                    else -> size.width * 0.5f
                }

                val startY = 27.dp.toPx()
                val endY = size.height

                val curvedPath = Path().apply {
                    moveTo(startX, startY)
                    cubicTo(
                        x1 = startX, y1 = startY + (endY - startY) * 0.4f,
                        x2 = endX, y2 = startY + (endY - startY) * 0.6f,
                        x3 = endX, y3 = endY
                    )
                }

                drawPath(
                    path = curvedPath,
                    color = AccentGreen.copy(alpha = 0.45f),
                    style = Stroke(
                        width = 7.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 18f), 0f)
                    )
                )
            }
        }

        // ── Timeline Hub Node & Content Core ────────────────────────────────
        Column(
            horizontalAlignment = currentAlignment,
            modifier = Modifier.fillMaxWidth(0.78f)
        ) {
            // Stylized Game Progress Hub Node Indicator Bubble
            Surface(
                modifier = Modifier
                    .size(54.dp)
                    .border(3.dp, AccentGreen, CircleShape),
                shape = CircleShape,
                color = Color(0xFF161B17),
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (event) {
                            is TimelineEvent.Turn -> Icons.Default.Adjust
                            is TimelineEvent.MatchMoment -> when (event.moment.type) {
                                MomentType.PHOTO -> Icons.Default.CameraAlt
                                MomentType.AUDIO -> Icons.Default.Mic
                                MomentType.EMOJI -> Icons.Default.EmojiEmotions
                            }
                        },
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Event details card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2520)),
                border = BorderStroke(1.dp, Color(0xFF2C352E)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(12.dp)) {
                    when (event) {
                        is TimelineEvent.Turn -> TimelineTurnCardContent(turn = event.summary)
                        is TimelineEvent.MatchMoment -> TimelineMomentCardContent(moment = event.moment, context = context)
                    }
                }
            }
            Spacer(modifier = Modifier.height(35.dp))
        }
    }
}

// ── Shared Content UI Subcomponents ──────────────────────────────────────────

@Composable
private fun TimelineTurnCardContent(turn: TurnSummary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1.1f)) {
            Text(
                text = "TURN ${turn.turnNumber}",
                color = Color.Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp
            )
            Text(
                text = turn.playerName.uppercase(),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(2f)
        ) {
            turn.dartDisplays.forEach { dart -> MiniDartChip(label = dart) }
            repeat(3 - turn.dartDisplays.size) { MiniDartChip(label = "—", empty = true) }
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "+${turn.turnScore}",
                color = AccentGreen,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            turn.remainingAfter?.let { rem ->
                Text(
                    text = "$rem left",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun TimelineMomentCardContent(moment: Moment, context: Context) {
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val isPlaying = activePlayer != null

    val audioFile = remember(moment.contentValue) { resolveMediaFile(context, moment.contentValue) }
    val imageModel = remember(moment.contentValue) { resolveMediaModel(context, moment.contentValue) }

    DisposableEffect(moment.idMoment) {
        onDispose {
            activePlayer?.let { player ->
                try { if (player.isPlaying) player.stop() } catch (_: Exception) {}
                player.release()
            }
        }
    }

    when (moment.type) {
        MomentType.PHOTO -> {
            AsyncImage(
                model = imageModel,
                contentDescription = "Match Snapshot",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(135.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
        }
        MomentType.AUDIO -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (isPlaying) {
                            activePlayer?.let { player ->
                                try { if (player.isPlaying) player.stop() } catch (_: Exception) {}
                                player.release()
                            }
                            activePlayer = null
                        } else {
                            if (audioFile.exists()) {
                                try {
                                    val newPlayer = MediaPlayer().apply {
                                        setAudioAttributes(
                                            AudioAttributes.Builder()
                                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                                .build()
                                        )
                                        setDataSource(audioFile.absolutePath)
                                        prepare()
                                        start()
                                        setOnCompletionListener {
                                            it.release()
                                            activePlayer = null
                                        }
                                    }
                                    activePlayer = newPlayer
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Playback error", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "Audio file missing!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xFF2C352E))
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = AccentGreen
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (isPlaying) "Playing note..." else "Listen to Voice Note",
                    color = Color.LightGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        MomentType.EMOJI -> {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(moment.contentValue, fontSize = 44.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun MiniDartChip(label: String, empty: Boolean = false) {
    Box(
        modifier = Modifier
            .background(
                color = if (empty) Color(0xFF0F1510) else Color(0xFF252B26),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (empty) Color(0xFF2A3030) else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}