package com.example.darts.dto

import com.example.darts.db.entities.Battle
import com.example.darts.db.entities.Game
import com.example.darts.db.entities.Moment
import com.example.darts.db.entities.Participate
import com.example.darts.db.entities.Player
import com.example.darts.db.entities.PlayerCareerStats
import com.example.darts.db.entities.PlayerLegStats

data class MomentAttachment(
    val idMoment: Int,      // Moment id, or the player id when momentType == "AVATAR"
    val momentType: String, // "PHOTO", "AUDIO" or "AVATAR"
    val fileName: String,   // e.g., "moment_123.jpg"
    val base64Data: String  // The actual binary file converted to string
)

data class PlayerExportPayload(
    val players: List<Player>,
    val careerStats: List<PlayerCareerStats> = emptyList(),
    val battles: List<Battle>,
    val participations: List<Participate>,
    val games: List<Game>,
    val moments: List<Moment>,
    val legStats: List<PlayerLegStats>,
    val attachments: List<MomentAttachment> = emptyList()
)