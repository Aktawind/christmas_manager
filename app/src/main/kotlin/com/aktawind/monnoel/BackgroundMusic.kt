package com.aktawind.monnoel

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import com.aktawind.monnoel.core.model.MusicTrack

/**
 * La petite musique de fond : trois airs originaux (`res/raw`, composés par `tools/music/`),
 * au choix, au volume réglé. Elle joue en boucle, seulement quand l'application est à l'écran,
 * et se tait si une autre application prend le son.
 */
class BackgroundMusic(private val context: Context) {
    private var player: MediaPlayer? = null
    private var track: MusicTrack = MusicTrack.WALTZ
    private var volume: Float = 0.3f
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
            val p = player ?: MediaPlayer.create(context, track.resource, attributes, audio.generateAudioSessionId())?.apply {
                isLooping = true
                setVolume(volume, volume)
            }.also { player = it }
            if (p?.isPlaying == false) p.start()
        }
    }

    /** Change d'air (il repart du début) ou de volume, tout de suite. */
    fun configure(track: MusicTrack, volume: Float) {
        runCatching {
            this.volume = volume
            player?.setVolume(volume, volume)
            if (track != this.track) {
                this.track = track
                val wasPlaying = player?.isPlaying == true
                player?.release()
                player = null
                if (wasPlaying) play()
            }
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

    private val MusicTrack.resource: Int
        get() = when (this) {
            MusicTrack.WALTZ -> R.raw.music_box
            MusicTrack.LULLABY -> R.raw.music_lullaby
            MusicTrack.COCOA -> R.raw.music_cocoa
        }
}
