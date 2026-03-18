package com.betona.jebudo.ui.restaurant

import androidx.lifecycle.ViewModel
import com.betona.jebudo.data.model.Restaurant
import com.betona.jebudo.data.repository.TideRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class RestaurantViewModel @Inject constructor(
    tideRepository: TideRepository
) : ViewModel() {
    private val _restaurant = MutableStateFlow(tideRepository.getRestaurant())
    val restaurant: StateFlow<Restaurant> = _restaurant.asStateFlow()
}
