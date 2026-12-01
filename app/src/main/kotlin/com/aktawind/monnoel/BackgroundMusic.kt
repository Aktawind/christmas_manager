package com.aktawind.monnoel

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer

/**
 * La petite musique de fond (une valse de boîte à musique originale, `res/raw/music_box.ogg`,
 * composée par `tools/music/compose.py`). Elle joue doucement, en boucle, seulement quand
 * l'application est à l'écran, et se tait si une autre application prend le son.
 */
class BackgroundMusic(private val context: Context) {
    private var player: MediaPlayer? = null
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> player?.start()
                else -> player?.takeIf { it.isPlaying }?.pause()
            }
        }
        .build()

    fun play() {
        runCatching {
            if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
            val p = player ?: MediaPlayer.create(context, R.raw.music_box, attributes, audio.generateAudioSessionId())?.apply {
                isLooping = true
                setVolume(VOLUME, VOLUME)
            }.also { player = it }
            if (p?.isPlaying == false) p.start()
        }
    }

    fun pause() {
        runCatching {
            player?.takeIf { it.isPlaying }?.pause()
            audio.abandonAudioFocusRequest(focus)
        }
    }

    fun release() {
        runCatching {
            player?.release()
            audio.abandonAudioFocusRequest(focus)
        }
        player = null
    }

    private companion object {
        /** Toute douce : un fond, jamais au premier plan. */
        const val VOLUME = 0.3f
    }
}
