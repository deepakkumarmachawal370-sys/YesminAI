package com.yesmin.ai.core.tools

import java.util.Locale
import kotlin.math.abs

/** Offline calculator. Supports + - * / % ^ and brackets. No code is evaluated. */
object Calculator {

    private val fillerRegex = Regex("kitna hai|kitne hain|kya hai|calculate karo|calculate|kitna|hai|=")
    private val timesRegex = Regex("(?<=\\d)\\s*x\\s*(?=\\d)")

    fun looksLikeMath(text: String): Boolean {
        val cleaned = text.lowercase().replace(fillerRegex, " ").trim()
        if (cleaned.isEmpty() || cleaned.none { it.isDigit() }) return false
        val allowed = "+-*/%^().x×"
        val onlyMath = cleaned.all { it.isDigit() || it.isWhitespace() || it in allowed }
        return onlyMath && cleaned.any { it in "+-*/%^×" || it == 'x' }
    }

    fun evaluate(text: String): Double? {
        val normalized = text.lowercase()
            .replace(fillerRegex, " ")
            .replace('×', '*')
            .replace(timesRegex, "*")
            .trim()
        return try {
            val result = ExpressionParser(normalized).parse()
            if (result.isFinite()) result else null
        } catch (e: Exception) {
            null
        }
    }

    fun format(value: Double): String =
        if (value % 1.0 == 0.0 && abs(value) < 1e15) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        }
}

private class ExpressionParser(private val s: String) {

    private var pos = 0

    fun parse(): Double {
        val value = expression()
        skipSpaces()
        require(pos == s.length) { "Unexpected text" }
        return value
    }

    private fun expression(): Double {
        var value = term()
        while (true) {
            skipSpaces()
            value = when {
                match('+') -> value + term()
                match('-') -> value - term()
                else -> return value
            }
        }
    }

    private fun term(): Double {
        var value = factor()
        while (true) {
            skipSpaces()
            value = when {
                match('*') -> value * factor()
                match('/') -> value / factor()
                match('%') -> value % factor()
                else -> return value
            }
        }
    }

    private fun factor(): Double {
        skipSpaces()
        if (match('-')) return -factor()
        val base = atom()
        skipSpaces()
        return if (match('^')) Math.pow(base, factor()) else base
    }

    private fun atom(): Double {
        skipSpaces()
        if (match('(')) {
            val value = expression()
            skipSpaces()
            require(match(')')) { "Missing )" }
            return value
        }
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
        require(start != pos) { "Number expected" }
        return s.substring(start, pos).toDouble()
    }

    private fun match(c: Char): Boolean {
        if (pos < s.length && s[pos] == c) {
            pos++
            return true
        }
        return false
    }

    private fun skipSpaces() {
        while (pos < s.length && s[pos].isWhitespace()) pos++
    }
}

/** Offline unit conversion like "5 km ko miles mein" or "10 c to f". */
object UnitConverter {

    private val regex = Regex("^([\\d.]+)\\s*([a-z]+)\\s*(?:ko|to|in|mein|me)\\s*([a-z]+)(?:\\s*(?:mein|me))?$")

    private val aliases = mapOf(
        "miles" to "mile", "kilometer" to "km", "kilometers" to "km", "kilo" to "kg",
        "pound" to "lb", "pounds" to "lb", "celsius" to "c", "fahrenheit" to "f",
        "meter" to "m", "meters" to "m", "feet" to "ft", "foot" to "ft", "inches" to "inch",
        "litre" to "l", "liter" to "l", "litres" to "l", "liters" to "l", "gallon" to "gal"
    )

    private val conversions: Map<Pair<String, String>, (Double) -> Double> = mapOf(
        ("km" to "mile") to { v: Double -> v * 0.621371 },
        ("mile" to "km") to { v: Double -> v / 0.621371 },
        ("m" to "ft") to { v: Double -> v * 3.28084 },
        ("ft" to "m") to { v: Double -> v / 3.28084 },
        ("cm" to "inch") to { v: Double -> v * 0.393701 },
        ("inch" to "cm") to { v: Double -> v / 0.393701 },
        ("kg" to "lb") to { v: Double -> v * 2.20462 },
        ("lb" to "kg") to { v: Double -> v / 2.20462 },
        ("c" to "f") to { v: Double -> v * 9.0 / 5.0 + 32.0 },
        ("f" to "c") to { v: Double -> (v - 32.0) * 5.0 / 9.0 },
        ("l" to "gal") to { v: Double -> v * 0.264172 },
        ("gal" to "l") to { v: Double -> v / 0.264172 }
    )

    fun convert(text: String): String? {
        val match = regex.find(text.lowercase().trim()) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val from = aliases[match.groupValues[2]] ?: match.groupValues[2]
        val target = aliases[match.groupValues[3]] ?: match.groupValues[3]
        val convert = conversions[from to target] ?: return null
        return "${Calculator.format(value)} $from = ${Calculator.format(convert(value))} $target"
    }
}
