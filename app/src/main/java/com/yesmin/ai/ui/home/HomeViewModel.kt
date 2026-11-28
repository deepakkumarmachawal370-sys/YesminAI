package com.yesmin.ai.ui.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel : ViewModel() {

    private val _status = MutableStateFlow("Phase 1 skeleton ready. Voice and AI come in later phases.")
    val status: StateFlow<String> = _status.asStateFlow()
}
