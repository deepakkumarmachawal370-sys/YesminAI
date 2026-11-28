package com.yesmin.ai.core.tools

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import com.yesmin.ai.core.data.Item
import com.yesmin.ai.core.data.LocalStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Handles offline commands: memory, notes, todos, alarm, timer, time, calendar,
 * calculator, and unit conversion. Returns null when the text is not one of these.
 */
object ToolRouter {

    fun handle(context: Context, input: String): String? {
        val text = input.trim()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^yesmin[,.]?\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
        if (text.isEmpty()) return null
        val lower = text.lowercase()
        val store = LocalStore(context)

        return when {
            lower.startsWith("yaad rakho") -> {
                val item = afterPrefix(text, "yaad rakho")
                if (item.isBlank()) {
                    "Kya yaad rakhna hai? Jaise: yaad rakho: mera favourite color neela hai."
                } else {
                    store.addItem("memories", item)
                    "Yaad rakh liya: $item"
                }
            }

            lower.startsWith("yaad bhool jao") -> {
                val target = afterPrefix(text, "yaad bhool jao")
                if (store.deleteMatching("memories", target)) {
                    "Bhool gaya: $target"
                } else {
                    "Aisi koi yaad nahi mili."
                }
            }

            lower == "meri yaadein" || lower == "yaadein dikhao" ->
                render(store.items("memories"), "Abhi koi yaad save nahi hai.") { "- ${it.text}" }

            lower.startsWith("note likho") -> {
                val body = afterPrefix(text, "note likho")
                if (body.isBlank()) {
                    "Note mein kya likhna hai?"
                } else {
                    store.addItem("notes", body)
                    "Note save ho gaya: $body"
                }
            }

            lower == "notes dikhao" || lower == "mere notes" ->
                render(store.items("notes"), "Abhi koi note nahi hai.") { "- ${it.text}" }

            lower.startsWith("todo add") || lower.startsWith("todo:") -> {
                val body = afterPrefix(text, if (lower.startsWith("todo add")) "todo add" else "todo")
                if (body.isBlank()) {
                    "Todo mein kya add karna hai?"
                } else {
                    store.addItem("todos", body)
                    "Todo add ho gaya: $body"
                }
            }

            lower == "todo" || lower == "todo dikhao" || lower == "todo list" ->
                render(store.items("todos"), "Abhi koi todo nahi hai.") {
                    (if (it.done) "[x] " else "[ ] ") + it.text
                }

            lower.startsWith("todo done") -> {
                val target = afterPrefix(text, "todo done")
                if (store.markTodoDone(target)) "Todo done: $target" else "Aisa koi pending todo nahi mila."
            }

            lower.startsWith("calendar mein") -> {
                val body = if (text.contains(':')) {
                    text.substringAfter(':').trim()
                } else {
                    Regex("^calendar mein (daalo|add karo)\\s*", RegexOption.IGNORE_CASE)
                        .replace(text, "").trim()
                }
                if (body.isBlank()) "Event ka title kya hai?" else openCalendar(context, body)
            }

            lower.contains("alarm") -> setAlarm(context, lower)

            lower.contains("timer") -> setTimer(context, lower)

            lower in setOf("time kya hai", "abhi kitne baje hain", "abhi kitne baje", "samay kya hai", "time batao") -> {
                val now = SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date())
                "Abhi $now hai."
            }

            Calculator.looksLikeMath(text) ->
                Calculator.evaluate(text)?.let { "Jawab: ${Calculator.format(it)}" }
                    ?: "Ye calculation samajh nahi aayi."

            else -> UnitConverter.convert(lower)
        }
    }

    private fun afterPrefix(text: String, prefix: String): String =
        text.substring(prefix.length).trimStart(':', ' ').trim()

    private fun render(items: List<Item>, empty: String, line: (Item) -> String): String =
        if (items.isEmpty()) empty else items.joinToString("\n") { line(it) }

    private fun setAlarm(context: Context, lower: String): String {
        val match = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|baje)").find(lower)
            ?: return "Kis time par alarm chahiye? Jaise: alarm lagao 7 baje."
        var hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].ifBlank { "0" }.toInt()
        when (match.groupValues[3]) {
            "pm" -> if (hour < 12) hour += 12
            "am" -> if (hour == 12) hour = 0
        }
        if (hour !in 0..23 || minute !in 0..59) return "Ye time sahi nahi hai."

        val intent = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "YESMIN alarm")
            .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            "Clock app mein alarm set karne ke liye khol rahi hoon: %02d:%02d.".format(hour, minute)
        } catch (e: ActivityNotFoundException) {
            "Clock app nahi mili."
        }
    }

    private fun setTimer(context: Context, lower: String): String {
        val match = Regex("(\\d+)\\s*(second|sec|minute|min|ghanta|hour)").find(lower)
            ?: return "Kitne time ka timer chahiye? Jaise: 5 minute ka timer lagao."
        val amount = match.groupValues[1].toInt()
        val seconds = when (match.groupValues[2]) {
            "second", "sec" -> amount
            "minute", "min" -> amount * 60
            else -> amount * 3600
        }
        val intent = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "YESMIN timer")
            .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            "Clock app mein $amount ${match.groupValues[2]} ka timer khol rahi hoon."
        } catch (e: ActivityNotFoundException) {
            "Clock app nahi mili."
        }
    }

    private fun openCalendar(context: Context, title: String): String {
        val intent = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            "Calendar mein \"$title\" ka event draft khul raha hai. Time wahan set karein."
        } catch (e: ActivityNotFoundException) {
            "Calendar app nahi mili."
        }
    }
}
