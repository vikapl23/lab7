package com.lab.vibrationanalyzer.presentation.ai

import com.lab.vibrationanalyzer.core.error.ErrorMapper
import com.lab.vibrationanalyzer.data.repository.VibrationRepositoryImpl
import com.lab.vibrationanalyzer.domain.device.IVibrationClassifier
import com.lab.vibrationanalyzer.domain.model.ModelSpec
import com.lab.vibrationanalyzer.domain.model.VibrationClass
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import com.lab.vibrationanalyzer.testutil.reading
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AiViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val live = VibrationRepositoryImpl()

    /** «Модель», яка завжди бачить спробу злому (або кидає помилку). */
    private class FakeClassifier(private val fail: Boolean = false) : IVibrationClassifier {
        var closed = false
        override val description = "fake model"
        override fun predict(window: FloatArray): FloatArray {
            if (fail) throw IllegalStateException("Interpreter error: tensor shape mismatch")
            assertEquals(ModelSpec.INPUT_SIZE, window.size)
            return floatArrayOf(0.02f, 0.03f, 0.05f, 0.9f)
        }
        override fun close() { closed = true }
    }

    /**
     * Інференс іде на Dispatchers.Default (справжній потік), тому чекаємо в РЕАЛЬНОМУ часі:
     * віртуальний час runTest «пролітає» 5 с миттєво, і тест падав би під навантаженням.
     */
    private suspend fun <T> awaitReal(block: suspend () -> T): T =
        withContext(Dispatchers.Default) { withTimeout(5_000) { block() } }

    /** 1.5 с відліків по 10 мс — вистачає на повне вікно моделі. */
    private fun feed(ms: Long = 1_500) {
        var t = 0L
        while (t <= ms) {
            live.publish(reading(rms = 2f, x = if ((t / 10) % 2 == 0L) 8f else -8f, timestampMs = t).copy(sensorTimeMs = t))
            t += 10
        }
    }

    @Test
    fun modelLoadFailureIsShownAsGenericMessage() = runTest {
        val vm = AiViewModel(live) { throw java.io.FileNotFoundException("vibration_classifier.tflite") }
        val s = vm.state.value
        assertFalse(s.modelLoaded)
        assertTrue(s.error!!.startsWith(ErrorMapper.GENERIC_MESSAGE))
    }

    @Test
    fun fullWindowProducesInsightAndPublishesIt() = runTest {
        val vm = AiViewModel(live) { FakeClassifier() }
        assertTrue(vm.state.value.modelLoaded)
        assertEquals("fake model", vm.state.value.modelDescription)
        feed()
        val s = awaitReal { vm.state.first { it.insight != null } }
        assertEquals(VibrationClass.TAMPER, s.insight!!.rawTop)
        assertTrue(s.thread.isNotEmpty())
        assertEquals(s.insight, live.aiInsight.value)
    }

    @Test
    fun disablingClearsInsight() = runTest {
        val vm = AiViewModel(live) { FakeClassifier() }
        feed(300)
        assertTrue(vm.state.value.bufferedFrames > 0)
        vm.onAction(AiAction.EnabledToggled(false))
        assertFalse(vm.state.value.enabled)
        assertEquals(0, vm.state.value.bufferedFrames)
        assertNull(live.aiInsight.value)
        feed(1_500)   // вимкнено — відліки ігноруються
        assertNull(vm.state.value.insight)
    }

    @Test
    fun inferenceErrorDoesNotCrash() = runTest {
        val vm = AiViewModel(live) { FakeClassifier(fail = true) }
        feed()
        val s = awaitReal { vm.state.first { it.error != null } }
        assertEquals(ErrorMapper.GENERIC_MESSAGE, s.error)
    }
}
