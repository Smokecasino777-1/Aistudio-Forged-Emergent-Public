package com.example.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object AdminKillSwitchManager {
    var generationEnabled by mutableStateOf(true)
    var freeTierEnabled by mutableStateOf(true)
    var adsEnabled by mutableStateOf(true)
    var llmEnabled by mutableStateOf(true)
}
