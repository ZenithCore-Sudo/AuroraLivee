package com.aurora.live

import android.app.Application
import android.media.*
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class Session(val time: Long, val text: String)
data class SoundEvent(val time: Long, val def: LabelDef)

class MainVM(app: Application) : AndroidViewModel(app), SpeechEngine.Callback {
    val s = Settings(app)
    val lines = mutableStateListOf<String>()
    val soundLog = mutableStateListOf<SoundEvent>()
    val history = mutableStateListOf<Session>()
    var partial by mutableStateOf(""); private set
    var paused by mutableStateOf(false); private set
    var level by mutableFloatStateOf(0f); private set
    var labels by mutableStateOf(listOf<LabelDef>()); private set
    var btName by mutableStateOf<String?>(null); private set
    var status by mutableStateOf(""); private set
    var flashAt by mutableLongStateOf(0L); private set

    private val speech = SpeechEngine(app, this)
    private val bt = BtSpeaker(app)
    private val sound = SoundEngine(app, ::onSounds) { status = it }
    private val am = app.getSystemService(AudioManager::class.java)
    private val vib = app.getSystemService(Vibrator::class.java)
    private val hp = app.getSharedPreferences("history", 0)
    private val lastSeen = HashMap<String, Long>()
    private var started = false
    private var spoken = 0
    private var lastHit = 0L
    private var lastVib = 0L

    init {
        loadHistory()
        am.registerAudioDeviceCallback(object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(a: Array<out AudioDeviceInfo>?) = refreshBt()
            override fun onAudioDevicesRemoved(a: Array<out AudioDeviceInfo>?) = refreshBt()
        }, null)
        refreshBt()
    }
    private fun refreshBt() { btName = bt.device()?.productName?.toString() ?: if (bt.device() != null) "Bluetooth" else null }

    private fun loadHistory() {
        try {
            val arr = JSONArray(hp.getString("h", "[]"))
            for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); history.add(Session(o.getLong("t"), o.getString("x"))) }
        } catch (_: Exception) {}
    }
    private fun persist() {
        val arr = JSONArray(); history.forEach { arr.put(JSONObject().put("t", it.time).put("x", it.text)) }
        hp.edit().putString("h", arr.toString()).apply()
    }
    fun saveSession() {
        if (lines.isEmpty()) return
        history.add(0, Session(System.currentTimeMillis(), transcript()))
        while (history.size > 50) history.removeAt(history.size - 1)
        persist()
    }
    fun deleteSession(i: Int) { if (i in history.indices) { history.removeAt(i); persist() } }
    fun clearHistory() { history.clear(); persist() }

    fun start() {
        if (started) return
        started = true
        if (s.startPaused) paused = true else startSpeech()
        sound.start(viewModelScope); applySound()
    }
    private fun startSpeech() { speech.mask = s.maskProfanity; speech.offline = s.preferOffline; speech.start(s.lang) }
    fun applySound() { sound.paused = paused || !s.soundOn; sound.threshold = s.threshold }
    private fun buzz(ms: Long) { if (s.haptics) vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) }

    fun toggleHold() {
        paused = !paused; buzz(30)
        if (paused) { speech.stop(); bt.flush(); partial = ""; spoken = 0; labels = emptyList(); level = 0f }
        else startSpeech()
        applySound()
    }
    fun setLang(code: String) {
        s.lang = code; bt.setLang(code)
        if (started && !paused) { speech.stop(); startSpeech() }
    }
    fun clear() { if (s.autoSave) saveSession(); lines.clear(); partial = ""; spoken = 0 }
    fun transcript() = lines.joinToString("\n")
    private fun say(t: String) { bt.volume = s.btVolume; bt.speak(t, s.btRate, s.btPitch, s.lang) }

    private fun onSounds(list: List<Pair<String, Float>>) {
        var defs = list.mapNotNull { Labels.byKey[it.first] }.filter { it.key !in s.disabled }
        if (s.onlyAlerts) defs = defs.filter { it.alert }
        defs = defs.take(s.chips.toInt().coerceAtLeast(1))
        val now = System.currentTimeMillis()
        val gap = (s.logGap * 1000).toLong()
        if (defs.isNotEmpty()) {
            labels = defs; lastHit = now
            defs.forEach { d ->
                if (now - (lastSeen[d.key] ?: 0L) > gap) {
                    soundLog.add(0, SoundEvent(now, d))
                    while (soundLog.size > 200) soundLog.removeAt(soundLog.size - 1)
                    if (d.alert) flashAt = now
                }
                lastSeen[d.key] = now
            }
            if (s.vibrate && defs.any { it.alert } && now - lastVib > 3000) { lastVib = now; buzz(s.vibLen.toLong()) }
        } else if (now - lastHit > (s.linger * 1000).toLong()) labels = emptyList()
    }

    override fun onPartial(t: String) {
        if (paused) return
        partial = t
        if (s.speakBt && s.btMode == "words") {
            val stable = t.trim().split(Regex("\\s+")).dropLast(1)
            if (stable.size > spoken) { say(stable.drop(spoken).joinToString(" ")); spoken = stable.size }
        }
    }
    override fun onFinal(t: String) {
        if (paused) return
        var text = t.trim()
        if (s.autoCap) text = text.replaceFirstChar { it.uppercase() }
        if (s.addPeriod && text.isNotEmpty() && text.last() !in ".!?") text += "."
        if (s.speakBt) {
            if (s.btMode == "words") {
                val words = t.trim().split(Regex("\\s+"))
                if (words.size > spoken) say(words.drop(spoken).joinToString(" "))
            } else say(text)
        }
        spoken = 0; partial = ""
        val ts = if (s.timestamps) SimpleDateFormat("HH:mm:ss  ", Locale.getDefault()).format(Date()) else ""
        lines.add(ts + text)
    }
    override fun onLevel(l: Float) { level = l }
    override fun onStatus(s: String) { status = s }

    override fun onCleared() { saveSession(); speech.stop(); sound.stop(); bt.release() }
}
