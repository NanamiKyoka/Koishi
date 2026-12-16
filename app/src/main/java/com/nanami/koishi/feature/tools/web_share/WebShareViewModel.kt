package com.nanami.koishi.feature.tools.web_share

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow

class WebShareViewModel(
    application: Application,
    private val engine: WebShareEngine
) : AndroidViewModel(application) {

    val uiState: StateFlow<WebShareUiState> = engine.uiState

    init {
        engine.refreshNetwork()
    }

    fun onEvent(event: WebShareUiEvent) {
        engine.onEvent(event)
    }
}
