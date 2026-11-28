package com.yesmin.ai.core.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherCommandTest {

    @Test
    fun cityBeforeKaMausam() {
        assertEquals("Delhi", WeatherCommand.parse("Delhi ka mausam"))
    }

    @Test
    fun mausamBeforeCity() {
        assertEquals("Mumbai", WeatherCommand.parse("mausam Mumbai"))
    }

    @Test
    fun normalTextIsNotWeather() {
        assertNull(WeatherCommand.parse("hello"))
    }
}
