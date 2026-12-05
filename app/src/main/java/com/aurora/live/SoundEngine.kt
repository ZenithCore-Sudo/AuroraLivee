package com.aurora.live

import android.content.Context
import kotlinx.coroutines.*
import org.tensorflow.lite.task.audio.classifier.AudioClassifier

/** Live sound detection with YAMNet (521 classes) from the device microphone. */
class SoundEngine(
    private val ctx: Context,
    private val onResult: (List<Pair<String, Float>>) -> Unit,
    private val onError: (String) -> Unit
) {
    @Volatile var paused = false
    @Volatile var threshold = 0.35f
    private var job: Job? = null

    fun start(scope: CoroutineScope) {
        job?.cancel()
        job = scope.launch(Dispatchers.Default) {
            try {
                val c = AudioClassifier.createFromFile(ctx, "yamnet.tflite")
                val tensor = c.createInputTensorAudio()
                val rec = c.createAudioRecord()
                rec.startRecording()
                try {
                    while (isActive) {
                        if (paused) { delay(250); continue }
                        tensor.load(rec)
                        val cats = c.classify(tensor).firstOrNull()?.categories.orEmpty()
                            .filter { it.score >= threshold }.sortedByDescending { it.score }
                            .map { it.label to it.score }
                        onResult(cats)
                        delay(400)
                    }
                } finally { rec.stop(); rec.release(); c.close() }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { onError("Sound detection off: add yamnet.tflite to app/src/main/assets") }
        }
    }
    fun stop() { job?.cancel() }
}
