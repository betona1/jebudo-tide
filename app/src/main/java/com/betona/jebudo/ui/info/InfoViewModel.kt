package com.betona.jebudo.ui.info

import androidx.lifecycle.ViewModel
import com.betona.jebudo.data.model.Spot
import com.betona.jebudo.data.repository.TideRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class InfoViewModel @Inject constructor(
    tideRepository: TideRepository
) : ViewModel() {
    private val _spots = MutableStateFlow(tideRepository.getSpots())
    val spots: StateFlow<List<Spot>> = _spots.asStateFlow()
}
