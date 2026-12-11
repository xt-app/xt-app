package com.xt.assistant

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore

object CommandHandler {

    // Tamil name (as speech recognizer writes it) -> name saved in your contacts. Edit freely.
    private val ALIASES = mapOf(
        "ரஞ்சித்" to "Ranjith",
        "ரஞ்சித்னா" to "Ranjith"
    )

    private val wakeRegex = Regex(
        "(?<![A-Za-z])(xt|x t|x\\.t\\.?|எக்ஸ்டி|எக்ஸ் டி|எக்ஸ்\\s*டி)[\\s,.]*" +
            "(going to|going|கோயிங் டு|கோயிங்டு|கோயிங்|கோயின் டு)",
        RegexOption.IGNORE_CASE
    )

    private val YT = listOf("youtube", "you tube", "யூடியூப்", "யூட்யூப்")
    private val GOOGLE = listOf("google", "கூகுள்", "கூகிள்")
    private val CALL = listOf("call", "கால்", "phone", "போன்", "கூப்பிடு", "அழை")
    private val OPEN = listOf("open", "ஓபன்", "திற")
    private val PLAY = listOf("play", "ப்ளே", "பிளே")

    private val FILLER = setOf(
        "going", "to", "in", "on", "search", "for", "play", "video", "videos", "please", "the", "a", "me", "my",
        "கோயிங்", "டு", "இன்", "சர்ச்", "ப்ளே", "பிளே", "வீடியோ", "பண்ணு", "பண்ணுங்க", "பண்ணி",
        "பண்ணுடா", "செய்", "செய்யுங்கள்", "ப்ளீஸ்", "பிளீஸ்", "பண்ணுங்கள்"
    )

    /** Text after the wake phrase ("" if only the wake phrase was said), null if no wake phrase. */
    fun afterWake(text: String): String? {
        val m = wakeRegex.find(text) ?: return null
        return text.substring(m.range.last + 1).trim()
    }

    fun handle(ctx: Context, raw: String): String {
        val cmd = raw.trim()
        val l = cmd.lowercase()
        return when {
            hasAny(l, YT) -> youtube(ctx, cmd, l)
            hasAny(l, GOOGLE) -> google(ctx, clean(cmd, GOOGLE))
            hasAny(l, CALL) -> call(ctx, clean(cmd, CALL))
            hasAny(l, OPEN) -> openApp(ctx, clean(cmd, OPEN))
            else -> google(ctx, cmd)
        }
    }

    private fun hasAny(l: String, words: List<String>) = words.any { l.contains(it) }

    /** Drops keyword/filler tokens, keeps the real query or name. */
    private fun clean(text: String, keywords: List<String>): String =
        text.split(Regex("\\s+"))
            .map { it.trim(',', '.', '?', '!') }
            .filter { t ->
                val lt = t.lowercase()
                t.isNotEmpty() && lt !in FILLER && keywords.none { lt.startsWith(it) }
            }
            .joinToString(" ")

    private fun launch(ctx: Context, intent: Intent): Boolean = try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        false
    }

    private fun youtube(ctx: Context, cmd: String, l: String): String {
        val q = clean(cmd, YT)
        val pm = ctx.packageManager
        if (q.isEmpty()) {
            pm.getLaunchIntentForPackage("com.google.android.youtube")?.let { launch(ctx, it) }
            return "YouTube திறக்குது"
        }
        val intent = if (hasAny(l, PLAY)) {
            Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(SearchManager.QUERY, q)
            }
        } else {
            Intent(Intent.ACTION_SEARCH).apply { putExtra(SearchManager.QUERY, q) }
        }.setPackage("com.google.android.youtube")
        if (!launch(ctx, intent)) {
            launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q))))
        }
        return "YouTube: $q"
    }

    private fun google(ctx: Context, q: String): String {
        if (!launch(ctx, Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q))) {
            launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))))
        }
        return "Google: $q"
    }

    private fun call(ctx: Context, name: String): String {
        val digits = name.filter { it.isDigit() }
        val number = if (digits.length >= 5) digits
        else findNumber(ctx, name) ?: findNumber(ctx, ALIASES[name] ?: "")
        if (number == null) return "'$name' contacts-ல கிடைக்கல"
        return try {
            ctx.startActivity(
                Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(number)))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            "Calling $name"
        } catch (e: SecurityException) {
            "Call permission இல்ல"
        }
    }

    private fun findNumber(ctx: Context, name: String): String? {
        if (name.isBlank()) return null
        ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"), null
        )?.use { if (it.moveToFirst()) return it.getString(0) }
        return null
    }

    private fun openApp(ctx: Context, name: String): String {
        val pm = ctx.packageManager
        val apps = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
        val hit = apps.firstOrNull { it.loadLabel(pm).toString().contains(name, ignoreCase = true) }
            ?: return "'$name' ஆப் கிடைக்கல"
        pm.getLaunchIntentForPackage(hit.activityInfo.packageName)?.let { launch(ctx, it) }
        return "Opening $name"
    }
}
