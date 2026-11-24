package com.lab.vibrationanalyzer.domain.engine

import com.lab.vibrationanalyzer.domain.model.VibrationState

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ЛР7. Медіанний фільтр і сценарій «Хибне спрацювання» з методички. */
class NoiseFilterTest {

    @Test
    fun singleSpikeIsRemovedCompletely() {
        val f = MedianNoiseFilter(5)
        repeat(10) { f.filter(0f, 9.81f, 0f) }
        val out = f.filter(25f, 9.81f, 0f)          // один викид +25 м/с² по X
        assertEquals(0f, out[0], 1e-6f)
        val next = f.filter(0f, 9.81f, 0f)
        assertEquals(0f, next[0], 1e-6f)
    }

    @Test
    fun twoSpikesInWindowOfFiveAreStillRemoved() {
        val f = MedianNoiseFilter(5)
        repeat(5) { f.filter(1f, 1f, 1f) }
        f.filter(30f, 1f, 1f)
        val out = f.filter(-30f, 1f, 1f)
        assertEquals(1f, out[0], 1e-6f)
    }

    @Test
    fun steadyChangePassesWithSmallDelay() {
        val f = MedianNoiseFilter(5)
        repeat(5) { f.filter(0f, 0f, 0f) }
        var last = 0f
        repeat(3) { last = f.filter(5f, 0f, 0f)[0] }   // через 3 відліки (60 мс) — уже нове значення
        assertEquals(5f, last, 1e-6f)
    }

    @Test
    fun beforeWindowIsFullValuesPassAsIs() {
        val f = MedianNoiseFilter(5)
        val out = f.filter(3f, 4f, 5f)
        assertEquals(3f, out[0]); assertEquals(4f, out[1]); assertEquals(5f, out[2])
    }

    /** Наскрізна перевірка: викид без фільтра дає CRITICAL (хибна тривога), з фільтром — ні. */
    @Test
    fun spikeCausesFalseCriticalOnlyWithoutFilter() {
        fun run(filter: NoiseFilter): VibrationState {
            val analyzer = VibrationAnalyzer()
            var worst = VibrationState.NORMAL
            for (i in 0 until 150) {
                val x = if (i == 100) 25f else 0f      // рівно один викид
                val v = filter.filter(x, 9.81f, 0f)
                val s = analyzer.process(v[0], v[1], v[2], i * 20_000_000L)
                if (s.state.ordinal > worst.ordinal) worst = s.state
            }
            return worst
        }
        assertEquals(VibrationState.CRITICAL, run(NoNoiseFilter))
        assertEquals(VibrationState.NORMAL, run(MedianNoiseFilter()))
    }

    /**
     * Тривала робоча вібрація (6 Гц) фільтром не «з'їдається»: RMS зменшується незначно
     * і стан лишається не нормальним — справжня проблема не буде прихована.
     */
    @Test
    fun sustainedVibrationIsNotSuppressed() {
        fun rms(filter: NoiseFilter): Float {
            val analyzer = VibrationAnalyzer()
            var r = 0f
            for (i in 0 until 200) {
                val t = i * 0.02
                val x = (kotlin.math.sin(2 * Math.PI * 6.0 * t) * 3.0).toFloat()
                val v = filter.filter(x, 9.81f, 0f)
                r = analyzer.process(v[0], v[1], v[2], i * 20_000_000L).rms
            }
            return r
        }
        val raw = rms(NoNoiseFilter)
        val filtered = rms(MedianNoiseFilter())
        assertTrue("сире $raw, після фільтра $filtered", filtered >= raw * 0.6f)
        assertTrue(VibrationState.fromRms(filtered) != VibrationState.NORMAL)
    }

    @Test(expected = IllegalArgumentException::class)
    fun evenWindowIsRejected() {
        MedianNoiseFilter(4)
    }
}
