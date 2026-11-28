package com.yesmin.ai.core.control

/** Device actions YESMIN can perform on the phone. */
sealed interface DeviceCommand {
    data class OpenApp(val appName: String) : DeviceCommand
    data class Scroll(val forward: Boolean) : DeviceCommand
    data object Back : DeviceCommand
    data object Home : DeviceCommand
    data object ReadScreen : DeviceCommand
    data class TapText(val target: String) : DeviceCommand
    data class TypeText(val text: String) : DeviceCommand
    data class YouTubeSearch(val query: String) : DeviceCommand
    data class Media(val action: MediaCommand) : DeviceCommand
    data class Volume(val up: Boolean) : DeviceCommand
}

enum class MediaCommand { PLAY, PAUSE, NEXT, PREVIOUS }

/**
 * Understands simple Hinglish/English commands offline.
 * Returns null when the text is not a device command (it goes to Gemini instead).
 */
object CommandParser {

    private val backWords = setOf("back", "back jao", "wapas jao", "wapas")
    private val homeWords = setOf("home", "home jao", "home screen par jao")
    private val readWords = setOf(
        "screen padho", "screen par kya hai", "screen pe kya hai", "screen read karo"
    )
    private val openSuffixes = listOf(" kholo", " khol do", " chalu karo", " open karo")

    private val playWords = setOf("play", "play karo", "chalao", "gana chalao", "resume karo", "resume")
    private val pauseWords = setOf("pause", "pause karo", "ruko", "rok do")
    private val nextWords = setOf("next", "agla", "agla gana", "next gana", "agla video", "next video")
    private val previousWords = setOf(
        "previous", "pichla", "pichla gana", "previous gana", "pichla video", "previous video"
    )
    private val volumeUpWords = setOf(
        "volume badhao", "volume up", "awaaz badhao", "volume badha do", "awaaz badha do"
    )
    private val volumeDownWords = setOf(
        "volume kam karo", "volume down", "awaaz kam karo", "volume ghatao"
    )
    private val youTubeSuffixes = listOf(
        " search karo", " search kar do", " chalao", " play karo", " dhoondo", " dhundo", " search"
    )

    fun parse(input: String): DeviceCommand? {
        val text = input.trim()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^yesmin[,.]?\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
        if (text.isEmpty()) return null
        val lower = text.lowercase()

        return when {
            lower.startsWith("youtube par ") -> {
                val rest = text.substring("youtube par ".length).trim()
                val suffix = youTubeSuffixes.firstOrNull { rest.lowercase().endsWith(it) }
                val query = if (suffix != null) rest.dropLast(suffix.length).trim() else rest
                DeviceCommand.YouTubeSearch(query)
            }
            lower.startsWith("likho ") -> DeviceCommand.TypeText(text.substring(6).trim())
            lower.startsWith("type karo ") -> DeviceCommand.TypeText(text.substring(10).trim())
            lower in playWords -> DeviceCommand.Media(MediaCommand.PLAY)
            lower in pauseWords -> DeviceCommand.Media(MediaCommand.PAUSE)
            lower in nextWords -> DeviceCommand.Media(MediaCommand.NEXT)
            lower in previousWords -> DeviceCommand.Media(MediaCommand.PREVIOUS)
            lower in volumeUpWords -> DeviceCommand.Volume(up = true)
            lower in volumeDownWords -> DeviceCommand.Volume(up = false)
            lower in backWords -> DeviceCommand.Back
            lower in homeWords -> DeviceCommand.Home
            lower in readWords -> DeviceCommand.ReadScreen
            lower.contains("scroll") -> DeviceCommand.Scroll(
                forward = !(lower.contains("upar") || lower.contains(" up"))
            )
            lower.startsWith("tap ") -> DeviceCommand.TapText(text.substring(4).trim())
            lower.endsWith(" par tap karo") ->
                DeviceCommand.TapText(text.dropLast(" par tap karo".length).trim())
            lower.endsWith(" dabao") -> DeviceCommand.TapText(text.dropLast(" dabao".length).trim())
            lower.startsWith("open ") -> DeviceCommand.OpenApp(text.substring(5).trim())
            openSuffixes.any { lower.endsWith(it) } -> {
                val suffix = openSuffixes.first { lower.endsWith(it) }
                DeviceCommand.OpenApp(text.dropLast(suffix.length).trim())
            }
            else -> null
        }
    }
}
