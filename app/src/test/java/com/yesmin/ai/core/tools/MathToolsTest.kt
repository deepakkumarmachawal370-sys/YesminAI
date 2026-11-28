package com.yesmin.ai.core.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MathToolsTest {

    @Test
    fun respectsOperatorPrecedence() {
        assertEquals(14.0, Calculator.evaluate("2+3*4")!!, 1e-9)
    }

    @Test
    fun handlesBrackets() {
        assertEquals(20.0, Calculator.evaluate("(2+3)*4")!!, 1e-9)
    }

    @Test
    fun understandsNaturalLanguage() {
        assertEquals(60.0, Calculator.evaluate("15 * 4 kitna hai")!!, 1e-9)
    }

    @Test
    fun xMeansTimes() {
        assertEquals(12.0, Calculator.evaluate("3 x 4")!!, 1e-9)
    }

    @Test
    fun divisionByZeroIsNull() {
        assertNull(Calculator.evaluate("1/0"))
    }

    @Test
    fun detectsMathOnly() {
        assertTrue(Calculator.looksLikeMath("15 * 4 kitna hai"))
        assertFalse(Calculator.looksLikeMath("hello"))
    }

    @Test
    fun formatsWholeNumbersWithoutDecimals() {
        assertEquals("60", Calculator.format(60.0))
    }

    @Test
    fun convertsKilometresToMiles() {
        val result = UnitConverter.convert("5 km ko miles mein")
        assertNotNull(result)
        assertTrue(result!!.contains("3.106855"))
    }

    @Test
    fun convertsCelsiusToFahrenheit() {
        val result = UnitConverter.convert("100 c to f")
        assertNotNull(result)
        assertTrue(result!!.contains("212"))
    }
}
