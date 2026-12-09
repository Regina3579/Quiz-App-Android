package com.regina.quizisland.audio

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityManager
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.datasource.RawResourceDataSource
import com.regina.quizisland.data.ProMode

/**
 * Background music: one looping track at 18 % × the volume slider, with a
 * 0.9 s crossfade between tracks. Like the iOS "ambient" session it does not
 * take audio focus, so it mixes with other apps instead of stopping them.
 * It drops to 25 % while TalkBack is on, and pauses when the app is hidden.
 *
 * Only `music_map` exists today; every other track name falls back to it
 * (and the Pro modes to `music_pro` once that file is added).
 */
@OptIn(UnstableApi::class)
class Music(private val context: Context, private val settings: AudioSettings) {
    private val players = arrayOfNulls<ExoPlayer>(2)
    private var active = 0
    private var playing: String? = null
    private var ducked = false
    private var inForeground = true
    private val handler = Handler(Looper.getMainLooper())
    private var fadeStep: Runnable? = null

    private val accessibility = context.getSystemService(AccessibilityManager::class.java)

    init {
        ducked = accessibility?.isTouchExplorationEnabled == true
        accessibility?.addTouchExplorationStateChangeListener { on ->
            ducked = on
            applyVolume()
        }
    }

    private val target: Float
        get() = LEVEL * settings.musicVolume * (if (ducked) DUCKED else 1f)

    fun play(track: String) {
        val resolved = resolve(track)
        if (resolved == playing) return
        playing = resolved
        if (!settings.musicOn || !inForeground) return
        val res = rawId(resolved)
        if (res == 0) return
        crossfadeTo(res)
    }

    /** Called when a setting changes in the sound sheet. */
    fun applySettings() {
        val current = players[active]
        when {
            !settings.musicOn -> fadeOutAll()
            current == null || !current.isPlaying -> {
                val wanted = playing
                playing = null
                wanted?.let { play(it) }
            }
            else -> applyVolume()
        }
    }

    fun onForeground() {
        inForeground = true
        if (!settings.musicOn) return
        val current = players[active]
        if (current != null && current.playbackState != Player.STATE_IDLE) {
            current.volume = target
            current.play()
        } else {
            val wanted = playing
            playing = null
            wanted?.let { play(it) }
        }
    }

    fun onBackground() {
        inForeground = false
        cancelFade()
        players.forEachIndexed { i, p ->
            if (i != active) { p?.stop(); p?.volume = 0f } else p?.pause()
        }
    }

    private fun applyVolume() {
        cancelFade()
        players[active]?.volume = target
    }

    private fun player(i: Int): ExoPlayer = players[i] ?: ExoPlayer.Builder(context)
        // Music only plays while the game is on screen, so no wake lock (and no WAKE_LOCK permission).
        .setWakeMode(C.WAKE_MODE_NONE)
        .build().also {
        it.setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_GAME).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            /* handleAudioFocus = */ false,
        )
        it.repeatMode = Player.REPEAT_MODE_ONE
        it.volume = 0f
        players[i] = it
    }

    private fun crossfadeTo(res: Int) {
        val outgoing = players[active]
        val nextIndex = if (outgoing == null || !outgoing.isPlaying) active else 1 - active
        val incoming = player(nextIndex)
        incoming.setMediaItem(MediaItem.fromUri(RawResourceDataSource.buildRawResourceUri(res)))
        incoming.prepare()
        incoming.volume = 0f
        incoming.play()
        val from = if (nextIndex != active) outgoing else null
        active = nextIndex
        fade(incoming, from)
    }

    private fun fade(incoming: ExoPlayer?, outgoing: ExoPlayer?) {
        cancelFade()
        val steps = 18
        val startOut = outgoing?.volume ?: 0f
        var step = 0
        val r = object : Runnable {
            override fun run() {
                step += 1
                val t = step / steps.toFloat()
                incoming?.volume = target * t
                outgoing?.volume = startOut * (1 - t)
                if (step < steps) handler.postDelayed(this, FADE_MS / steps)
                else { outgoing?.stop(); fadeStep = null }
            }
        }
        fadeStep = r
        handler.post(r)
    }

    private fun fadeOutAll() {
        val current = players[active] ?: return
        cancelFade()
        val start = current.volume
        val steps = 18
        var step = 0
        val r = object : Runnable {
            override fun run() {
                step += 1
                current.volume = start * (1 - step / steps.toFloat())
                if (step < steps) handler.postDelayed(this, FADE_MS / steps)
                else { current.pause(); fadeStep = null }
            }
        }
        fadeStep = r
        handler.post(r)
    }

    private fun cancelFade() {
        fadeStep?.let { handler.removeCallbacks(it) }
        fadeStep = null
    }

    private fun resolve(name: String): String {
        if (rawId(name) != 0) return name
        if (name in PRO_FALLBACKS && rawId(PRO_TRACK) != 0) return PRO_TRACK
        return MAP_TRACK
    }

    @SuppressLint("DiscouragedApi") // optional tracks may be added later without code changes
    private fun rawId(name: String) = context.resources.getIdentifier(name, "raw", context.packageName)

    companion object {
        private const val LEVEL = 0.18f
        private const val DUCKED = 0.25f
        private const val FADE_MS = 900L
        const val MAP_TRACK = "music_map"
        const val PRO_TRACK = "music_pro"
        const val BOOK_TRACK = "music_book"
        private val PRO_FALLBACKS = setOf("music_timed", "music_lightning", "music_perfect",
            "music_jewel", "music_category", "music_daily")

        private val ISLAND_TRACKS = listOf("music_jungle", "music_galaxy", "music_dino", "music_ocean",
            "music_explorer", "music_blossom", "music_science", "music_brain", "music_ancient", "music_champion")

        fun islandTrack(id: Int) = ISLAND_TRACKS.getOrElse(id) { MAP_TRACK }

        fun modeTrack(mode: ProMode) = when (mode) {
            ProMode.TimedChallenge -> "music_timed"
            ProMode.LightningRound -> "music_lightning"
            ProMode.PerfectRun -> "music_perfect"
            ProMode.GemsRush -> "music_jewel"
            ProMode.CategoryMaster -> "music_category"
            ProMode.DailyChallenge -> "music_daily"
        }
    }
}
