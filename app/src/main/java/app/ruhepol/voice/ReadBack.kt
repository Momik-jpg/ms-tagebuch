package app.ruhepol.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Liest auf Wunsch vor, was erkannt wurde. Nutzt die Sprachausgabe des Handys; die App
 * selbst sendet nichts ins Internet.
 */
class ReadBack(context: Context) {
    private var ready = false
    private var pending: String? = null
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
        if (ready) {
            tts.language = Locale.getDefault()
            tts.setSpeechRate(0.9f)
            pending?.let { speak(it) }; pending = null
        }
    }

    fun speak(text: String) {
        if (!ready) { pending = text; return }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ruhepol")
    }

    fun shutdown() { tts.stop(); tts.shutdown() }
}
