package com.aurora.live

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Continuous live transcription: restarts the recognizer after every phrase. */
class SpeechEngine(private val ctx: Context, private val cb: Callback) {
    interface Callback {
        fun onPartial(t: String); fun onFinal(t: String); fun onLevel(l: Float); fun onStatus(s: String)
    }
    private var rec: SpeechRecognizer? = null
    private val h = Handler(Looper.getMainLooper())
    private var running = false
    private var lang = "en-US"
    @Volatile var mask = true
    @Volatile var offline = false

    fun start(l: String) { lang = l; running = true; h.post { create(); listen() } }
    fun stop() { running = false; h.removeCallbacksAndMessages(null); h.post { rec?.destroy(); rec = null } }

    private fun create() {
        rec?.destroy()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { cb.onStatus("Speech recognition not available on this device"); return }
        rec = SpeechRecognizer.createSpeechRecognizer(ctx).apply { setRecognitionListener(listener) }
    }
    private fun listen() {
        if (!running) return
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
            putExtra("android.speech.extra.MASK_OFFENSIVE_WORDS", mask)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, offline)
        }
        rec?.startListening(i)
    }
    private fun first(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()

    private val listener = object : RecognitionListener {
        override fun onResults(r: Bundle?) { val t = first(r); if (t.isNotBlank()) cb.onFinal(t); h.postDelayed({ listen() }, 120) }
        override fun onPartialResults(r: Bundle?) { val t = first(r); if (t.isNotBlank()) cb.onPartial(t) }
        override fun onError(e: Int) {
            if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) { cb.onStatus("Microphone permission needed"); return }
            if (e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || e == SpeechRecognizer.ERROR_CLIENT) h.post { create() }
            h.postDelayed({ listen() }, 350)
        }
        override fun onRmsChanged(rms: Float) = cb.onLevel(((rms + 2f) / 12f).coerceIn(0f, 1f))
        override fun onReadyForSpeech(p: Bundle?) { cb.onStatus("") }
        override fun onBeginningOfSpeech() {}
        override fun onBufferReceived(b: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(t: Int, p: Bundle?) {}
    }
}
