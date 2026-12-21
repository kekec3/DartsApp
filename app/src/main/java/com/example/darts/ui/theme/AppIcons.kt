package com.example.darts.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import com.example.darts.R

object AppIcons {
    val Battles @Composable get() = painterResource(R.drawable.battle_icon)
    val Players @Composable get() = painterResource(R.drawable.players_icon)
    val Statistics @Composable get() = painterResource(R.drawable.statistics_icon)
    val Moments @Composable get() = painterResource(R.drawable.top_moments_icon)
    val Map @Composable get() = painterResource(R.drawable.map_icon)
}
