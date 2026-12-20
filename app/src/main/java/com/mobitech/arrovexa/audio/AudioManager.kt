package com.mobitech.arrovexa.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.mobitech.arrovexa.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class Sfx(val res: Int) {
    SELECT(R.raw.sfx_select),
    ESCAPE(R.raw.sfx_escape),
    BLOCKED(R.raw.sfx_blocked),
    HEART_LOSS(R.raw.sfx_heart_loss),
    HINT(R.raw.sfx_hint),
    CLICK(R.raw.sfx_click),
    COIN(R.raw.sfx_coin),
    LEVEL_COMPLETE(R.raw.sfx_level_complete),
    ACHIEVEMENT(R.raw.sfx_achievement),
    DAILY_REWARD(R.raw.sfx_daily_reward),
}

enum class MusicTrack(val res: Int) { MAIN(R.raw.music_main), RELAX(R.raw.music_relax) }

enum class Haptic { LIGHT, MEDIUM, HEAVY, SUCCESS }

/**
 * Sound effects (SoundPool), looping background music (MediaPlayer) and vibration.
 * Music only plays while the app is in the foreground; [onForeground]/[onBackground] are driven by
 * the process lifecycle so no audio keeps running in the background.
 */
@Singleton
class AudioManager @Inject constructor(@ApplicationContext private val context: Context) {
    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val pool: SoundPool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build()
    private val ids = HashMap<Sfx, Int>()
    private val loaded = HashSet<Int>()

    private var player: MediaPlayer? = null
    private var currentTrack: MusicTrack? = null
    private var wantedTrack: MusicTrack = MusicTrack.MAIN
    private var foreground = false

    var soundEnabled = true
    var vibrationEnabled = true
    /** Off until the saved settings are applied, so music never plays against the player's choice. */
    var musicEnabled = false
        set(value) {
            field = value
            refreshMusic()
        }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded += sampleId }
        Sfx.entries.forEach { ids[it] = pool.load(context, it.res, 1) }
    }

    fun play(sfx: Sfx, volume: Float = 1f) {
        if (!soundEnabled) return
        val id = ids[sfx] ?: return
        if (id !in loaded) return
        pool.play(id, volume, volume, 1, 0, 1f)
    }

    fun vibrate(kind: Haptic) {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val (ms, amp) = when (kind) {
            Haptic.LIGHT -> 12L to 60
            Haptic.MEDIUM -> 25L to 140
            Haptic.HEAVY -> 60L to 255
            Haptic.SUCCESS -> 40L to 120
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        }
    }

    fun setTrack(track: MusicTrack) {
        wantedTrack = track
        refreshMusic()
    }

    fun onForeground() {
        foreground = true
        refreshMusic()
    }

    fun onBackground() {
        foreground = false
        refreshMusic()
    }

    private fun refreshMusic() {
        val shouldPlay = foreground && musicEnabled
        if (!shouldPlay) {
            player?.let { if (it.isPlaying) it.pause() }
            return
        }
        if (currentTrack != wantedTrack || player == null) {
            player?.release()
            player = runCatching {
                MediaPlayer.create(context, wantedTrack.res)?.apply {
                    isLooping = true
                    setVolume(0.45f, 0.45f)
                }
            }.getOrNull()
            currentTrack = wantedTrack
        }
        player?.let { if (!it.isPlaying) runCatching { it.start() } }
    }
}
