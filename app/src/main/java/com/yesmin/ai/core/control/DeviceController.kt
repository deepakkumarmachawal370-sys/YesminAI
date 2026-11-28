package com.yesmin.ai.core.control

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Runs device commands. Sensitive taps must be confirmed by the user first. */
class DeviceController(private val context: Context) {

    private val launcher = AppLauncher(context)
    private val media = MediaControl(context)

    fun needsConfirmation(command: DeviceCommand): Boolean {
        if (command !is DeviceCommand.TapText) return false
        val target = command.target.lowercase()
        return SENSITIVE_WORDS.any { target.contains(it) }
    }

    fun execute(command: DeviceCommand): String = when (command) {
        is DeviceCommand.OpenApp -> openApp(command.appName)

        is DeviceCommand.Scroll -> withService { s ->
            if (s.scroll(command.forward)) {
                "Scroll kar diya."
            } else {
                "Is screen par scroll karne ki jagah nahi mili."
            }
        }

        DeviceCommand.Back -> withService { s ->
            if (s.goBack()) "Back ja rahi hoon." else "Back action nahi chala."
        }

        DeviceCommand.Home -> withService { s ->
            if (s.goHome()) "Home par ja rahi hoon." else "Home action nahi chala."
        }

        DeviceCommand.ReadScreen -> withService { s ->
            s.readScreen().ifBlank { "Screen par padhne layak text nahi mila." }
        }

        is DeviceCommand.TapText -> withService { s ->
            if (s.tapText(command.target)) {
                "\"${command.target}\" par tap kar diya."
            } else {
                "\"${command.target}\" screen par nahi mila."
            }
        }

        is DeviceCommand.TypeText -> withService { s ->
            if (s.typeText(command.text)) {
                "Likh diya."
            } else {
                "Koi text field focus mein nahi hai, ya ye password field hai."
            }
        }

        is DeviceCommand.YouTubeSearch -> youTubeSearch(command.query)

        is DeviceCommand.Media -> media.perform(command.action)

        is DeviceCommand.Volume -> media.adjustVolume(command.up)
    }

    private fun openApp(name: String): String {
        if (name.isBlank()) return "Kaunsa app kholna hai?"
        val app = launcher.findApp(name)
            ?: return "\"$name\" naam ka app installed apps mein nahi mila."
        return if (launcher.launch(app)) {
            "${app.label} khol rahi hoon."
        } else {
            "${app.label} ko khol nahi paayi."
        }
    }

    /**
     * Opens YouTube's search page. If the YouTube app is installed, Android opens
     * it there; otherwise the browser opens. No YouTube API key or login is needed.
     */
    private fun youTubeSearch(query: String): String {
        if (query.isBlank()) return "YouTube par kya search karna hai?"
        val uri = Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(query))
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            "YouTube par \"$query\" search kar rahi hoon."
        } catch (e: ActivityNotFoundException) {
            "YouTube ya browser app nahi mili."
        }
    }

    private fun withService(block: (YesminAccessibilityService) -> String): String {
        val service = YesminAccessibilityService.instance
            ?: return "Screen control ke liye pehle Accessibility permission on karein. App Control screen par jaayein."
        return block(service)
    }

    companion object {
        private val SENSITIVE_WORDS = listOf(
            "send", "pay", "payment", "transfer", "buy", "order", "purchase",
            "delete", "remove", "uninstall", "confirm", "submit", "logout",
            "sign out", "call", "bhejo", "paisa", "bhugtan"
        )
    }
}

/** Entry point used by voice and chat. Returns a reply if the text was a device command. */
object DeviceCommands {
    fun tryHandle(context: Context, text: String): String? {
        val command = CommandParser.parse(text) ?: return null
        val controller = DeviceController(context)
        if (controller.needsConfirmation(command)) {
            return "Ye kaam sensitive hai. Ise App Control screen par confirm karke chalayein."
        }
        return controller.execute(command)
    }
}
