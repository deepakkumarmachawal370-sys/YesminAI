package com.yesmin.ai.ui.control

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.yesmin.ai.core.control.CommandParser
import com.yesmin.ai.core.control.DeviceCommand
import com.yesmin.ai.core.control.DeviceController
import com.yesmin.ai.core.control.YesminAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppControlViewModel(application: Application) : AndroidViewModel(application) {

    private val controller = DeviceController(application)

    val connected: StateFlow<Boolean> = YesminAccessibilityService.connected

    private val _log = MutableStateFlow<List<String>>(emptyList())
    val log: StateFlow<List<String>> = _log.asStateFlow()

    private val _pending = MutableStateFlow<DeviceCommand?>(null)
    val pending: StateFlow<DeviceCommand?> = _pending.asStateFlow()

    fun submit(input: String) {
        val clean = input.trim()
        if (clean.isEmpty()) return
        append("Aap: $clean")

        val command = CommandParser.parse(clean)
        if (command == null) {
            append("YESMIN: Ye command samajh nahi aayi. Example: 'WhatsApp kholo', 'scroll karo', 'back jao'.")
            return
        }

        if (controller.needsConfirmation(command)) {
            _pending.value = command
            return
        }
        append("YESMIN: ${controller.execute(command)}")
    }

    fun confirmPending() {
        val command = _pending.value ?: return
        _pending.value = null
        append("YESMIN: ${controller.execute(command)}")
    }

    fun cancelPending() {
        _pending.value = null
        append("YESMIN: Kaam cancel kar diya.")
    }

    fun describe(command: DeviceCommand): String = when (command) {
        is DeviceCommand.TapText ->
            "\"${command.target}\" par tap karna hai? Ye kaam payment, bhejna ya delete ho sakta hai."
        else -> "Ye kaam karna hai?"
    }

    private fun append(line: String) {
        _log.value = (_log.value + line).takeLast(60)
    }
}
