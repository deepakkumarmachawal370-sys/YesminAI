package com.yesmin.ai.ui.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel : ViewModel() {

    private val _greeting = MutableStateFlow("Namaste! Main YESMIN hoon. Batao, aaj kya kaam karna hai?")
    val greeting: StateFlow<String> = _greeting.asStateFlow()
}
