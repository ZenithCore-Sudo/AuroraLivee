package com.aurora.live

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.*
import kotlin.reflect.KProperty

class PrefState<T : Any>(private val sp: SharedPreferences, private val key: String, private val def: T, reg: MutableList<PrefState<*>>) {
    private val st = mutableStateOf(read())
    init { reg.add(this) }
    @Suppress("UNCHECKED_CAST")
    private fun read(): T = when (def) {
        is Float -> sp.getFloat(key, def) as T
        is Boolean -> sp.getBoolean(key, def) as T
        is String -> sp.getString(key, def)!! as T
        is Int -> sp.getInt(key, def) as T
        else -> def
    }
    operator fun getValue(r: Any?, p: KProperty<*>): T = st.value
    operator fun setValue(r: Any?, p: KProperty<*>, v: T) {
        st.value = v
        sp.edit().apply {
            when (v) {
                is Float -> putFloat(key, v); is Boolean -> putBoolean(key, v)
                is String -> putString(key, v); is Int -> putInt(key, v)
            }
        }.apply()
    }
    fun reset() { st.value = def; sp.edit().remove(key).apply() }
}

class Settings(ctx: Context) {
    private val reg = mutableListOf<PrefState<*>>()
    private val sp = ctx.getSharedPreferences("aurora", Context.MODE_PRIVATE)
    private fun <T : Any> p(key: String, def: T) = PrefState(sp, key, def, reg)
    init { Pal.index = sp.getInt("theme", 0) }

    // Appearance
    var theme by p("theme", 0)
    var bg by p("bg", "particles")
    var waveStyle by p("waveStyle", "flow")
    var waveTop by p("waveTop", true)
    var waveHeight by p("waveHeight", 1f)
    var waveSpeed by p("waveSpeed", 1f)
    var micGain by p("micGain", 1f)
    var bgDim by p("bgDim", 0f)
    var particles by p("particles", 40f)
    var animations by p("animations", true)
    var keepOn by p("keepOn", true)
    var haptics by p("haptics", true)
    var startPaused by p("startPaused", false)
    // Text
    var textSize by p("textSize", 28f)
    var fontStyle by p("fontStyle", "sans")
    var fontWeight by p("fontWeight", "medium")
    var lineSpacing by p("lineSpacing", 1.35f)
    var letterSpacing by p("letterSpacing", 0f)
    var textAlign by p("textAlign", "left")
    var textColor by p("textColor", "white")
    var highContrast by p("highContrast", false)
    var showPartial by p("showPartial", true)
    var autoScroll by p("autoScroll", true)
    var timestamps by p("timestamps", false)
    var fadeOld by p("fadeOld", true)
    var autoCap by p("autoCap", true)
    var addPeriod by p("addPeriod", false)
    // Speech
    var lang by p("lang", "en-US")
    var maskProfanity by p("maskProfanity", true)
    var preferOffline by p("preferOffline", false)
    // Bluetooth
    var speakBt by p("speakBt", true)
    var btMode by p("btMode", "words")
    var btRate by p("btRate", 1.0f)
    var btPitch by p("btPitch", 1.0f)
    var btVolume by p("btVolume", 1.0f)
    // Sounds
    var soundOn by p("soundOn", true)
    var onlyAlerts by p("onlyAlerts", false)
    var vibrate by p("vibrate", true)
    var vibLen by p("vibLen", 250)
    var alertFlash by p("alertFlash", true)
    var threshold by p("threshold", 0.35f)
    var chips by p("chips", 4f)
    var linger by p("linger", 1.5f)
    var logGap by p("logGap", 4f)
    // Data
    var autoSave by p("autoSave", true)

    var disabled by mutableStateOf(sp.getStringSet("disabled", emptySet())!!.toSet())
        private set
    fun setLabel(key: String, on: Boolean) {
        disabled = if (on) disabled - key else disabled + key
        sp.edit().putStringSet("disabled", disabled).apply()
    }
    fun setAllLabels(on: Boolean) {
        disabled = if (on) emptySet() else Labels.all.map { it.key }.toSet()
        sp.edit().putStringSet("disabled", disabled).apply()
    }
    fun pickTheme(i: Int) { theme = i; Pal.index = i }
    fun resetAll() {
        reg.forEach { it.reset() }
        disabled = emptySet(); sp.edit().remove("disabled").apply(); Pal.index = 0
    }
}

val LANGUAGES = listOf(
    "en-US" to "English (US)", "en-GB" to "English (UK)", "es-ES" to "Español", "fr-FR" to "Français",
    "de-DE" to "Deutsch", "it-IT" to "Italiano", "pt-BR" to "Português (BR)", "nl-NL" to "Nederlands",
    "pl-PL" to "Polski", "ru-RU" to "Русский", "uk-UA" to "Українська", "tr-TR" to "Türkçe",
    "ar-SA" to "العربية", "hi-IN" to "हिन्दी", "ja-JP" to "日本語", "ko-KR" to "한국어",
    "zh-CN" to "中文 (简体)", "th-TH" to "ไทย", "vi-VN" to "Tiếng Việt", "id-ID" to "Bahasa Indonesia",
    "sv-SE" to "Svenska"
)
