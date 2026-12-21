package com.example.darts.ui.screens.score_entry

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.ui.graphics.vector.ImageVector

sealed class EntryMethod(val label: String) {
    object BoardButtons : EntryMethod("Board")

    object ScoreInput : EntryMethod("Score")

    object Voice : EntryMethod("Voice")

    object Camera : EntryMethod("Camera")

    object Cricket : EntryMethod("Cricket")
}

internal fun methodIcon(method: EntryMethod): ImageVector = when (method) {
    is EntryMethod.BoardButtons -> Icons.Default.GridOn
    is EntryMethod.ScoreInput   -> Icons.Default.Keyboard
    is EntryMethod.Voice        -> Icons.Default.Mic
    is EntryMethod.Camera       -> Icons.Default.Videocam
    is EntryMethod.Cricket      -> Icons.Default.SportsCricket
}
