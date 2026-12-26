package app.ruhepol.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Spracheingabe, die so lange zuhört, bis man selbst auf „Fertig“ tippt.
 *
 * Androids Spracherkennung beendet sich normalerweise nach der ersten kurzen Pause. Darum wird
 * sie nach jedem erkannten Satz (und nach Stille) sofort wieder gestartet und der Text
 * zusammengesetzt. Bevorzugt wird die Erkennung direkt auf dem Gerät (Android 12+), damit keine
 * Audiodaten das Telefon verlassen. Die App selbst hat keine Internet-Berechtigung.
 */
class VoiceRecognizer(private val context: Context) {
    var listening by mutableStateOf(false)
        private set
    /** Gesamter bisher erkannter Text inklusive des gerade gesprochenen Teils. */
    var text by mutableStateOf("")
        private set
    var level by mutableFloatStateOf(0f)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    var onDevice by mutableStateOf(false)
        private set

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private val committed = StringBuilder()
    private var partial = ""
    private var wantListening = false
    private var onFinished: ((String) -> Unit)? = null
    private var hardErrors = 0
    private var startedAt = 0L

    val available: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context) ||
        (Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context))

    /** Startet eine neue Aufnahme. [onDone] bekommt am Schluss den gesamten Text. */
    fun start(onDone: (String) -> Unit) {
        release()
        onFinished = onDone
        committed.clear(); partial = ""; text = ""; error = null; hardErrors = 0
        wantListening = true
        startedAt = System.currentTimeMillis()
        listening = true
        listenAgain(recreate = true)
    }

    /** Beendet die Aufnahme (wartet kurz auf das letzte Stück und liefert dann den Text). */
    fun finish() {
        if (!wantListening) { deliver(); return }
        wantListening = false
        listening = false
        recognizer?.stopListening()
        // Falls der Dienst kein Endergebnis mehr schickt: nach kurzer Zeit trotzdem abschliessen.
        main.postDelayed({ deliver() }, 1500)
    }

    fun stop() {
        wantListening = false
        onFinished = null
        release()
    }

    private fun deliver() {
        commitPartial()
        release()
        val cb = onFinished ?: return
        onFinished = null
        cb(fullText())
    }

    private fun release() {
        main.removeCallbacksAndMessages(null)
        recognizer?.destroy(); recognizer = null
        listening = false; level = 0f
    }

    private fun fullText() = (committed.toString() + " " + partial).trim().replace(Regex("\\s+"), " ")

    private fun commitPartial() {
        if (partial.isNotBlank()) { committed.append(' ').append(partial.trim()); partial = "" }
        text = fullText()
    }

    private fun create(): SpeechRecognizer =
        if (Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            onDevice = true; SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            onDevice = false; SpeechRecognizer.createSpeechRecognizer(context)
        }

    private fun listenAgain(recreate: Boolean) {
        if (!wantListening) return
        // Sicherheitsgrenze: nach 15 Minuten automatisch beenden
        if (System.currentTimeMillis() - startedAt > 15 * 60_000L) { finish(); return }
        if (recreate || recognizer == null) {
            recognizer?.destroy()
            recognizer = create().also { it.setRecognitionListener(listener) }
        }
        try {
            recognizer?.startListening(intent())
        } catch (_: Exception) {
            main.postDelayed({ listenAgain(recreate = true) }, 400)
        }
    }

    private fun intent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        // Längere Pausen erlauben (nicht jeder Sprachdienst beachtet das, darum der Neustart).
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 6000L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 15000L)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { listening = true }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) { level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() { level = 0f }
        override fun onPartialResults(partialResults: Bundle?) {
            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let {
                if (it.isNotBlank()) { partial = it; text = fullText() }
            }
        }
        override fun onResults(results: Bundle?) {
            val r = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (r.isNotBlank()) partial = r
            commitPartial()
            hardErrors = 0
            if (wantListening) main.postDelayed({ listenAgain(recreate = false) }, 120) else deliver()
        }
        override fun onError(e: Int) {
            level = 0f
            commitPartial()
            if (!wantListening) { deliver(); return }
            when (e) {
                // Nichts gesagt oder Pause: einfach weiter zuhören
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    main.postDelayed({ listenAgain(recreate = false) }, 120)
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT, SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> {
                    if (++hardErrors > 5) fail(e) else main.postDelayed({ listenAgain(recreate = true) }, 400)
                }
                else -> fail(e)
            }
        }
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun fail(e: Int) {
        error = e
        wantListening = false
        deliver()
    }
}
