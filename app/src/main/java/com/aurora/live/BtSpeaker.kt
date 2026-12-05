package com.aurora.live

import android.content.Context
import android.media.*
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale

/**
 * Speaks words ONLY to a connected Bluetooth output. Text is synthesized to a file and played with
 * MediaPlayer pinned to the Bluetooth device. If no Bluetooth device is connected, nothing is played
 * (never falls back to the phone speaker).
 */
class BtSpeaker(private val ctx: Context) {
    private val am = ctx.getSystemService(AudioManager::class.java)
    private val h = Handler(Looper.getMainLooper())
    private var ready = false
    private var n = 0
    private val queue = ArrayDeque<File>()
    private var playing = false
    private var player: MediaPlayer? = null
    @Volatile var volume = 1f
    private val tts: TextToSpeech = TextToSpeech(ctx) { ok ->
        ready = ok == TextToSpeech.SUCCESS
        tts_listener()
    }

    fun device(): AudioDeviceInfo? = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_HEARING_AID ||
            it.type == AudioDeviceInfo.TYPE_BLE_BROADCAST
    }

    fun setLang(tag: String) { if (ready) tts.language = Locale.forLanguageTag(tag) }

    fun speak(text: String, rate: Float, pitch: Float, lang: String) {
        if (!ready || device() == null || text.isBlank()) return
        tts.setSpeechRate(rate); tts.setPitch(pitch); tts.language = Locale.forLanguageTag(lang)
        val f = File(ctx.cacheDir, "bt_${n++}.wav")
        tts.synthesizeToFile(text, Bundle(), f, f.name)
    }

    private fun tts_listener() {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onError(id: String?) {}
            override fun onDone(id: String?) { h.post { queue.add(File(ctx.cacheDir, id!!)); next() } }
        })
    }

    private fun next() {
        if (playing) return
        val f = queue.removeFirstOrNull() ?: return
        val dev = device()
        if (dev == null) { f.delete(); next(); return }
        playing = true
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                setDataSource(f.path)
                setPreferredDevice(dev); setVolume(volume, volume)
                setOnCompletionListener { it.release(); f.delete(); playing = false; next() }
                setOnErrorListener { mp, _, _ -> mp.release(); f.delete(); playing = false; next(); true }
                prepare(); start()
            }
        } catch (e: Exception) { f.delete(); playing = false; next() }
    }

    fun flush() { queue.forEach { it.delete() }; queue.clear(); tts.stop(); player?.release(); player = null; playing = false }
    fun release() { flush(); tts.shutdown() }
}
