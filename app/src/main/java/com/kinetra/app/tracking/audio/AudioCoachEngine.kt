package com.kinetra.app.tracking.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Native Android Text-to-Speech (TTS) engine for KINETRA Audio-Assisted Coaching.
 *
 * Responsibilities:
 * - Thread-safe TTS initialization with application context.
 * - Audio focus management with automatic ducking so background audio/music is lowered gently.
 * - Queue management and instant speech cancellation.
 * - Lifecycle management and leak-free resource release.
 * - Safe failover: TTS errors never interrupt GPS tracking or crash the foreground service.
 */
class AudioCoachEngine(context: Context) : TextToSpeech.OnInitListener {

    companion object {
        private const val TAG = "AudioCoachEngine"
        private const val UTTERANCE_PREFIX = "kinetra_coach_"
    }

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var tts: TextToSpeech? = null
    private val isInitialized = AtomicBoolean(false)
    private val initFailed = AtomicBoolean(false)
    @Volatile
    private var pendingSpeech: Pair<String, Boolean>? = null
    private var utteranceCounter = 0L

    private var audioFocusRequest: Any? = null // AudioFocusRequest on API 26+

    init {
        try {
            tts = TextToSpeech(appContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to instantiate TextToSpeech", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            try {
                // Set language to default locale or fallback to English
                val defaultLocale = Locale.getDefault()
                val langResult = engine.setLanguage(defaultLocale)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }

                // Athletic coaching audio attributes: navigation/guidance assistance speech
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                engine.setAudioAttributes(attributes)

                // Set utterance listener to release audio focus after speaking
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) {
                        abandonAudioFocus()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        abandonAudioFocus()
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        abandonAudioFocus()
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        abandonAudioFocus()
                    }
                })

                isInitialized.set(true)
                Log.i(TAG, "AudioCoachEngine successfully initialized.")
                pendingSpeech?.let { (queuedText, queuedFlush) ->
                    pendingSpeech = null
                    speak(queuedText, flushQueue = queuedFlush)
                }
            } catch (e: Exception) {
                initFailed.set(true)
                Log.e(TAG, "Error configuring TextToSpeech engine", e)
            }
        } else {
            initFailed.set(true)
            pendingSpeech = null
            Log.w(TAG, "TextToSpeech initialization returned status: $status")
        }
    }

    /**
     * Speaks the given announcement.
     *
     * @param text The text to speak.
     * @param flushQueue If true, cancels pending speech and plays immediately.
     */
    fun speak(text: String, flushQueue: Boolean = false) {
        if (text.isBlank() || initFailed.get()) return

        // Never interrupt active phone calls or ringtone audio
        val audioMode = audioManager?.mode
        if (audioMode == AudioManager.MODE_IN_CALL ||
            audioMode == AudioManager.MODE_IN_COMMUNICATION ||
            audioMode == AudioManager.MODE_RINGTONE
        ) {
            return
        }

        if (!isInitialized.get()) {
            pendingSpeech = text to flushQueue
            return
        }

        val engine = tts ?: return
        try {
            requestAudioFocus()

            val queueMode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "$UTTERANCE_PREFIX${++utteranceCounter}"

            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            engine.speak(text, queueMode, params, utteranceId)
        } catch (e: Exception) {
            Log.e(TAG, "Exception during speak call", e)
            abandonAudioFocus()
        }
    }

    /**
     * Immediately stops current speech and clears any queued announcements.
     */
    fun stopSpeaking() {
        pendingSpeech = null
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping TTS", e)
        } finally {
            abandonAudioFocus()
        }
    }

    /**
     * Shuts down the TTS engine and cleans up resources.
     */
    fun shutdown() {
        stopSpeaking()
        isInitialized.set(false)
        try {
            tts?.shutdown()
        } catch (e: Exception) {
            Log.e(TAG, "Error during TTS shutdown", e)
        }
        tts = null
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { /* No-op, transient ducking */ }
                    .build()
                audioFocusRequest = focusRequest
                am.requestAudioFocus(focusRequest)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_NOTIFICATION,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (_: Exception) {}
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest as? AudioFocusRequest
                if (req != null) {
                    am.abandonAudioFocusRequest(req)
                    audioFocusRequest = null
                }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Exception) {}
    }
}
