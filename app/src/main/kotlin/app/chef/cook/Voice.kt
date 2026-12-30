package app.chef.cook

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** The alarm sound and the phone's own voice, both at alarm volume so silent mode doesn't hide them. */
class Voice(context: Context) {
    private val appContext = context.applicationContext
    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes).build()
    private val ready = CompletableDeferred<Boolean>()
    private val speaking = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    private var count = 0
    private val tts: TextToSpeech = TextToSpeech(appContext) { status -> ready.complete(status == TextToSpeech.SUCCESS) }

    suspend fun alert(words: String, loud: Boolean) {
        audio.requestAudioFocus(focus)
        try {
            if (loud) ring()
            speak(words)
        } finally {
            audio.abandonAudioFocusRequest(focus)
        }
    }

    private suspend fun ring() {
        val uri = RingtoneManager.getActualDefaultRingtoneUri(appContext, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(attributes)
            player.setDataSource(appContext, uri)
            player.prepare()
            player.start()
            delay(RING_MS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The sound may be missing or unreadable. Speaking the alert matters more.
            Log.w("Chef", "Could not play the alarm sound", e)
        } finally {
            player.release()
        }
    }

    private suspend fun speak(words: String) {
        if (withTimeoutOrNull(5_000) { ready.await() } != true) return
        if (count == 0 && !setUp()) return
        val id = "line-${count++}"
        val done = CompletableDeferred<Unit>()
        speaking[id] = done
        val result = tts.speak(words, TextToSpeech.QUEUE_ADD, Bundle(), id)
        if (result == TextToSpeech.SUCCESS) withTimeoutOrNull(30_000) { done.await() }
        speaking.remove(id)
    }

    /** False when the only voice is an online one: Chef promises to stay offline, so it stays silent instead. */
    private fun setUp(): Boolean {
        tts.setAudioAttributes(attributes)
        tts.setSpeechRate(0.95f)
        tts.language = Locale.US
        // Some engines default to an online voice. Only use one that is on the phone.
        if (tts.voice?.isNetworkConnectionRequired == true) {
            val local = try {
                tts.voices?.filter { it.locale.language == "en" && !it.isNetworkConnectionRequired }
            } catch (_: RuntimeException) {
                null
            }?.maxByOrNull { it.quality }
            if (local == null || tts.setVoice(local) != TextToSpeech.SUCCESS) return false
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String) = Unit
            override fun onDone(id: String) { speaking[id]?.complete(Unit) }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String) { speaking[id]?.complete(Unit) }
            override fun onStop(id: String, interrupted: Boolean) { speaking[id]?.complete(Unit) }
        })
        return true
    }

    fun close() = tts.shutdown()

    private companion object { const val RING_MS = 2_500L }
}
