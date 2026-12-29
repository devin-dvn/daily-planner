package com.dvn.dailyplanner.alarm

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/** 기기의 한국어 음성으로 글을 읽는다. 다 쓰면 [close]를 불러야 한다. */
class NumberSpeaker(context: Context) {
    private val ready = CompletableDeferred<Boolean>()

    @Volatile
    private var finished: CompletableDeferred<Unit>? = null

    private lateinit var tts: TextToSpeech

    init {
        // 음성 엔진이 없으면 생성자 안에서 바로 실패가 올 수 있어, 그때는 tts를 건드리지 않는다.
        tts = TextToSpeech(context.applicationContext) { status ->
            ready.complete(status == TextToSpeech.SUCCESS && setUp())
        }
    }

    private fun setUp(): Boolean {
        if (tts.setLanguage(Locale.KOREAN) < TextToSpeech.LANG_AVAILABLE) return false
        // 알람 음량을 따르고 무음 모드에서도 들리게 한다.
        tts.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = finish()

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finish()
        })
        return true
    }

    private fun finish() {
        finished?.complete(Unit)
    }

    /** 읽을 수 있으면 true. 엔진 준비가 늦으면 기다리다가 포기한다. */
    suspend fun awaitReady(): Boolean = withTimeoutOrNull(READY_LIMIT_MS) { ready.await() } ?: false

    /** 다 읽을 때까지 기다린다. */
    suspend fun speak(text: String, rate: Float) {
        val done = CompletableDeferred<Unit>()
        finished = done
        tts.setSpeechRate(rate)
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "number") != TextToSpeech.SUCCESS) return
        withTimeoutOrNull(SPEAK_LIMIT_MS) { done.await() }
    }

    fun close() {
        tts.stop()
        tts.shutdown()
    }

    private companion object {
        const val READY_LIMIT_MS = 5_000L
        const val SPEAK_LIMIT_MS = 4_000L
    }
}
