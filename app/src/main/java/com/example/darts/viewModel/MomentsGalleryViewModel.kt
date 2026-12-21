package com.example.darts.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.darts.db.entities.Moment
import com.example.darts.db.entities.MomentType
import com.example.darts.db.repositories.MomentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MomentsGalleryViewModel @Inject constructor(
    momentRepository: MomentRepository,
) : ViewModel() {

    /** Photo moments of every game. */
    val photos: StateFlow<List<Moment>> = momentRepository.getAllMoments()
        .map { moments -> moments.filter { it.type == MomentType.PHOTO } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
