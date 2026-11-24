package com.lab.vibrationanalyzer.core.error

import com.google.gson.JsonSyntaxException
import com.lab.vibrationanalyzer.domain.device.ble.BleException
import com.lab.vibrationanalyzer.testutil.RecordingLogger
import java.io.IOException
import java.net.SocketTimeoutException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ЛР7. Технічні помилки → «Something went wrong» для користувача + повний stacktrace у лог;
 * помилки бізнес-логіки (валідація, BLE) → їхній текст.
 */
class ErrorHandlingTest {

    @Test
    fun classifiesByType() {
        assertTrue(ErrorMapper.classify(ValidationException("x")) is AppError.Business)
        assertTrue(ErrorMapper.classify(BleException("x")) is AppError.Business)
        assertTrue(ErrorMapper.classify(JsonSyntaxException("bad json")) is AppError.Parsing)
        assertTrue(ErrorMapper.classify(RuntimeException(NumberFormatException("x"))) is AppError.Parsing)
        assertTrue(ErrorMapper.classify(SocketTimeoutException()) is AppError.Network)
        assertTrue(ErrorMapper.classify(IOException("disk")) is AppError.Network)
        assertTrue(ErrorMapper.classify(SecurityException("perm")) is AppError.Device)
        assertTrue(ErrorMapper.classify(IllegalStateException("boom")) is AppError.Unknown)
    }

    @Test
    fun technicalErrorsAreHiddenFromUser() {
        assertEquals(ErrorMapper.GENERIC_MESSAGE, ErrorMapper.userMessage(JsonSyntaxException("Expected BEGIN_OBJECT")))
        assertEquals(ErrorMapper.GENERIC_MESSAGE, ErrorMapper.userMessage(IOException("Unable to resolve host")))
        assertEquals("Something went wrong", ErrorMapper.GENERIC_MESSAGE)
    }

    @Test
    fun businessErrorsKeepTheirText() {
        assertEquals("Поріг має бути числом", ErrorMapper.userMessage(ValidationException("Поріг має бути числом")))
        assertEquals(ErrorMapper.GENERIC_MESSAGE, ErrorMapper.userMessage(BusinessException(" ")))
        assertFalse(AppError.Business(ValidationException("x")).isTechnical)
        assertTrue(AppError.Unknown(RuntimeException()).isTechnical)
    }

    @Test
    fun handlerLogsOriginalStacktraceAndReturnsUserText() {
        val logger = RecordingLogger()
        val handler = ErrorHandler(logger)
        val boom = JsonSyntaxException("Expected BEGIN_OBJECT but was STRING")

        val shown = handler.handle("CLOUD", boom, "розбір відповіді")

        assertEquals(ErrorMapper.GENERIC_MESSAGE, shown)
        val entry = logger.entries.single()
        assertEquals('E', entry.level)
        assertEquals("CLOUD", entry.tag)
        assertSame(boom, entry.throwable)   // оригінальний виняток зі stacktrace — у Logcat
        assertTrue(entry.message.contains("Parsing"))
    }

    @Test
    fun handlerLogsBusinessErrorsAsWarnings() {
        val logger = RecordingLogger()
        val shown = ErrorHandler(logger).handle("RULES", ValidationException("Назва задовга"))
        assertEquals("Назва задовга", shown)
        assertEquals('W', logger.entries.single().level)
    }
}
