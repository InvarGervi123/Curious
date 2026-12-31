package io.github.invargervi123.curious

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.runtime.*
import java.text.BreakIterator
import java.util.Locale

class ReadAlong(private val context: Context, private val body: String) {
    private val main = Handler(Looper.getMainLooper())
    private val sentences = BreakIterator.getSentenceInstance(Locale.ENGLISH).apply { setText(body) }
    private var engine: TextToSpeech? = null
    private var ready = false
    private var generation = 0
    private var offset = 0
    var playing by mutableStateOf(false)
        private set
    var highlight by mutableStateOf<IntRange?>(null)
        private set
    var speed by mutableFloatStateOf(1f)
        private set

    fun changeSpeed() {
        speed = if (speed >= 2f) .75f else speed + .25f
        if (playing && ready) {
            pause()
            play()
        }
    }

    fun pause() {
        generation++
        playing = false
        engine?.stop()
    }

    fun stop() {
        pause()
        offset = 0
        highlight = null
    }

    fun close() {
        stop()
        engine?.shutdown()
        engine = null
        ready = false
    }

    private fun failed() {
        close()
        Toast.makeText(context, "Check your English speech engine and voice data.", Toast.LENGTH_LONG).show()
    }

    fun play() {
        playing = true
        if (ready) return speak()
        if (engine != null) return
        engine = TextToSpeech(context.applicationContext) { status ->
            main.post {
                val voice = engine ?: return@post
                if (status != TextToSpeech.SUCCESS || voice.setLanguage(Locale.ENGLISH) < 0)
                    return@post failed()
                voice.voices?.firstOrNull {
                    it.locale.language == "en" && !it.isNetworkConnectionRequired &&
                        "notInstalled" !in it.features.orEmpty()
                }?.let { voice.voice = it }
                ready = true
                if (playing) speak()
            }
        }
    }

    // A sentence is the fallback range until the engine reports finer timing.
    private fun speak() {
        val voice = engine ?: return
        while (offset < body.length && body[offset].isWhitespace()) offset++
        if (offset >= body.length) return stop()
        val start = offset
        val end = sentences.following(start)
        val token = (++generation).toString()
        highlight = start until end
        voice.setSpeechRate(speed)
        voice.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            private fun dispatch(id: String, action: () -> Unit) {
                main.post { if (id == token && id == generation.toString()) action() }
            }
            override fun onStart(id: String) {}
            override fun onRangeStart(id: String, from: Int, to: Int, frame: Int) = dispatch(id) {
                if (from >= 0 && to > from && start + to <= end) {
                    offset = start + from
                    highlight = offset until (start + to)
                }
            }
            override fun onDone(id: String) = dispatch(id) {
                offset = end
                speak()
            }
            override fun onError(id: String) = dispatch(id) { failed() }
        })
        if (voice.speak(body.substring(start, end), TextToSpeech.QUEUE_FLUSH, null, token) == TextToSpeech.ERROR)
            failed()
    }
}
