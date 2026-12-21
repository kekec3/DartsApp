package com.example.darts.viewModel.states

import com.example.darts.db.entities.Moment
import com.example.darts.viewModel.TurnSummary

/** One entry of a game timeline: a played turn or a moment captured between turns. */
sealed interface TimelineEvent {
    /** Stable identity for lazy lists. */
    val key: String

    /** [position] is the index of the turn in the chronologically sorted history. */
    data class Turn(val summary: TurnSummary, val position: Int) : TimelineEvent {
        override val key: String get() = "turn-$position"
    }

    data class MatchMoment(val moment: Moment) : TimelineEvent {
        override val key: String get() = "moment-${moment.idMoment}"
    }
}
