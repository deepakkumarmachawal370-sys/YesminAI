package com.yesmin.ai.core.control

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandParserTest {

    @Test
    fun openAppInHinglish() {
        assertEquals(DeviceCommand.OpenApp("YouTube"), CommandParser.parse("YouTube kholo"))
    }

    @Test
    fun wakeWordIsIgnored() {
        assertEquals(DeviceCommand.OpenApp("WhatsApp"), CommandParser.parse("Yesmin, WhatsApp kholo"))
    }

    @Test
    fun scrollDirections() {
        assertEquals(DeviceCommand.Scroll(true), CommandParser.parse("neeche scroll karo"))
        assertEquals(DeviceCommand.Scroll(false), CommandParser.parse("upar scroll karo"))
    }

    @Test
    fun tapTarget() {
        assertEquals(DeviceCommand.TapText("Login"), CommandParser.parse("Login par tap karo"))
    }

    @Test
    fun typeText() {
        assertEquals(DeviceCommand.TypeText("hello"), CommandParser.parse("likho hello"))
    }

    @Test
    fun youTubeSearchStripsSuffix() {
        assertEquals(
            DeviceCommand.YouTubeSearch("lofi music"),
            CommandParser.parse("YouTube par lofi music search karo")
        )
    }

    @Test
    fun mediaAndVolume() {
        assertEquals(DeviceCommand.Media(MediaCommand.PAUSE), CommandParser.parse("pause karo"))
        assertEquals(DeviceCommand.Media(MediaCommand.NEXT), CommandParser.parse("agla gana"))
        assertEquals(DeviceCommand.Volume(true), CommandParser.parse("volume badhao"))
    }

    @Test
    fun normalChatIsNotACommand() {
        assertNull(CommandParser.parse("kya haal hai"))
        assertNull(CommandParser.parse("Yesmin kya kar rahi ho"))
    }
}
