package com.aggro1025.jeopda.ui.folder.games

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.content.edit
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * 미니게임 효과음·진동.
 * 소리는 외부 파일 없이 앱 안에서 짧은 파형을 직접 만들어 낸다 (저작권 걱정 없는 합성음).
 * 소리 켬/끔·음량·진동 켬/끔은 미니게임 전용 설정(`GameFeedbackPrefs`)을 따른다.
 */
enum class GameSound { AIM, PLACE, MOVE, CAPTURE, ERROR, POINT, CLEAR, LEVEL_UP, TICK, WIN, LOSE, DRAW }

/**
 * 미니게임 전용 소리·진동 설정 (게임 목록·일시정지 창의 "소리·진동"에서 바꾼다).
 * 버튼 효과음 설정(jeopda_feedback)과 따로 저장하고, 한 번도 바꾸지 않았으면 버튼 설정 값을 처음 값으로 쓴다.
 */
object GameFeedbackPrefs {
    private fun game(context: Context) = context.getSharedPreferences("jeopda_game_feedback", Context.MODE_PRIVATE)
    private fun buttons(context: Context) = context.getSharedPreferences("jeopda_feedback", Context.MODE_PRIVATE)
    fun sound(context: Context) = game(context).getBoolean("sound", buttons(context).getBoolean("sound", true))
    fun vibration(context: Context) = game(context).getBoolean("vibration", buttons(context).getBoolean("vibration", true))
    fun volume(context: Context) = game(context).getInt("volume", buttons(context).getInt("volume", 30)).coerceIn(0, 100)
    fun setSound(context: Context, on: Boolean) = game(context).edit { putBoolean("sound", on) }
    fun setVibration(context: Context, on: Boolean) = game(context).edit { putBoolean("vibration", on) }
    fun setVolume(context: Context, volume: Int) = game(context).edit { putInt("volume", volume.coerceIn(0, 100)) }
}

class GameFeedback internal constructor(private val context: Context?, private val view: View?) {
    /** 설정에 따라 소리와 진동을 낸다. audio/haptic을 끄면 그쪽은 건너뛴다 (설정 화면 미리 듣기·미리 느끼기용) */
    fun play(sound: GameSound, audio: Boolean = true, haptic: Boolean = true) {
        val c = context ?: return
        if (audio && GameFeedbackPrefs.sound(c)) {
            val volume = GameFeedbackPrefs.volume(c)
            if (volume > 0) GameSynth.play(sound, volume)
        }
        if (haptic && GameFeedbackPrefs.vibration(c)) view?.let { v -> runCatching { v.performHapticFeedback(haptic(sound)) } }
    }

    private fun haptic(sound: GameSound): Int = when (sound) {
        GameSound.AIM, GameSound.MOVE, GameSound.TICK -> HapticFeedbackConstants.CLOCK_TICK
        GameSound.PLACE, GameSound.POINT -> HapticFeedbackConstants.KEYBOARD_TAP
        GameSound.CAPTURE, GameSound.CLEAR, GameSound.DRAW -> HapticFeedbackConstants.VIRTUAL_KEY
        GameSound.ERROR -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
        GameSound.LEVEL_UP, GameSound.WIN -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        GameSound.LOSE -> HapticFeedbackConstants.LONG_PRESS
    }
}

/** 화면 미리보기(인스펙션)에서는 아무 소리도 내지 않는다 */
@Composable
fun rememberGameFeedback(): GameFeedback {
    val context = LocalContext.current
    val view = LocalView.current
    val preview = LocalInspectionMode.current
    return remember(context, view, preview) { if (preview) GameFeedback(null, null) else GameFeedback(context, view) }
}

/** 값이 바뀔 때만 (처음 화면을 열 때·이어하기로 돌아올 때는 빼고) 실행한다 */
@Composable
fun <T> OnChange(value: T, action: suspend (old: T, new: T) -> Unit) {
    val last = remember { arrayOfNulls<Any?>(1).also { it[0] = value } }
    LaunchedEffect(value) {
        @Suppress("UNCHECKED_CAST") val old = last[0] as T
        last[0] = value
        if (old != value) action(old, value)
    }
}

private object GameSynth {
    private const val RATE = 22050
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "jeopda-game-sound").apply { isDaemon = true } }
    private val cache = HashMap<GameSound, FloatArray>()

    /** 음 하나: 주파수(Hz, 0이면 쉼), 길이(ms), 파형 */
    private class Note(val hz: Double, val ms: Int, val wave: Wave = Wave.SINE, val decay: Double = 6.0, val slideTo: Double = hz)
    private enum class Wave { SINE, SQUARE, TRIANGLE, WOOD }

    private fun notes(sound: GameSound): List<Note> = when (sound) {
        GameSound.AIM -> listOf(Note(1250.0, 28, decay = 9.0))
        GameSound.PLACE -> listOf(Note(190.0, 70, Wave.WOOD, decay = 11.0, slideTo = 150.0))
        GameSound.MOVE -> listOf(Note(560.0, 50, Wave.TRIANGLE, decay = 8.0))
        GameSound.CAPTURE -> listOf(Note(760.0, 45, Wave.TRIANGLE), Note(380.0, 70, Wave.WOOD, decay = 9.0))
        GameSound.ERROR -> listOf(Note(150.0, 90, Wave.SQUARE, decay = 3.0), Note(0.0, 25), Note(130.0, 110, Wave.SQUARE, decay = 3.0))
        GameSound.POINT -> listOf(Note(880.0, 40, Wave.TRIANGLE), Note(1320.0, 70, Wave.TRIANGLE))
        GameSound.CLEAR -> listOf(Note(660.0, 45, Wave.TRIANGLE), Note(880.0, 45, Wave.TRIANGLE), Note(1175.0, 90, Wave.TRIANGLE))
        GameSound.LEVEL_UP -> listOf(523.0, 659.0, 784.0).map { Note(it, 60, Wave.SQUARE, decay = 4.0) } + Note(1047.0, 160, Wave.SQUARE, decay = 3.0)
        GameSound.TICK -> listOf(Note(1600.0, 18, decay = 12.0))
        GameSound.WIN -> listOf(523.0, 659.0, 784.0).map { Note(it, 90, Wave.TRIANGLE, decay = 3.0) } + Note(1047.0, 320, Wave.TRIANGLE, decay = 2.0)
        GameSound.LOSE -> listOf(Note(392.0, 140, Wave.TRIANGLE, decay = 3.0), Note(330.0, 140, Wave.TRIANGLE, decay = 3.0),
            Note(262.0, 300, Wave.TRIANGLE, decay = 2.0, slideTo = 247.0))
        GameSound.DRAW -> listOf(Note(587.0, 110, Wave.TRIANGLE, decay = 3.0), Note(587.0, 200, Wave.TRIANGLE, decay = 2.5))
    }

    private fun render(sound: GameSound): FloatArray {
        val out = ArrayList<Float>()
        var noise = 12345
        for (note in notes(sound)) {
            val count = RATE * note.ms / 1000
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                if (note.hz <= 0) { out.add(0f); continue }
                val hz = note.hz + (note.slideTo - note.hz) * t
                phase += 2 * PI * hz / RATE
                val cycle = (phase / (2 * PI)) % 1.0
                var v = when (note.wave) {
                    Wave.SINE -> sin(phase)
                    Wave.SQUARE -> if (cycle < .5) .55 else -.55
                    Wave.TRIANGLE -> 1 - 4 * kotlin.math.abs(cycle - .5)
                    Wave.WOOD -> sin(phase) * .8 + sin(phase * 2.7) * .25
                }
                if (note.wave == Wave.WOOD && i < RATE / 160) { // 돌이 닿는 "탁" 소리
                    noise = noise * 1103515245 + 12345
                    v += ((noise ushr 16) and 0x7fff) / 16384.0 - 1.0
                }
                val attack = (i / (RATE * .004)).coerceAtMost(1.0) // 딸깍거림 없이 4ms 동안 올린다
                val release = ((count - i) / (RATE * .006)).coerceAtMost(1.0)
                out.add((v * exp(-note.decay * t) * attack * release).toFloat())
            }
        }
        return out.toFloatArray()
    }

    fun play(sound: GameSound, volume: Int) {
        runCatching {
            worker.execute {
                runCatching {
                    val wave = synchronized(cache) { cache.getOrPut(sound) { render(sound) } }
                    val gain = volume / 100f * 0.55f
                    val pcm = ShortArray(wave.size) { (wave[it].coerceIn(-1f, 1f) * gain * Short.MAX_VALUE).toInt().toShort() }
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                        .setAudioFormat(AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(pcm.size * 2)
                        .build()
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    // 다 울린 뒤 놓아준다 (다음 소리를 막지 않게 별도 스레드에서)
                    Thread {
                        Thread.sleep(pcm.size * 1000L / RATE + 120)
                        runCatching { track.stop() }
                        track.release()
                    }.apply { isDaemon = true }.start()
                }
            }
        }
    }
}
