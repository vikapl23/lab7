package com.lab.vibrationanalyzer.data.remote.source

import com.lab.vibrationanalyzer.domain.model.DeviceStatusReport

import com.lab.vibrationanalyzer.data.remote.CloudConfig

import com.google.gson.JsonParser
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** ЛР7. Формат запиту журналу подій у Firebase (multi-path PATCH) і в звичайний REST. */
class RetrofitEventUploaderTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() = server.shutdown()

    private fun report(id: Long) = EventReport(id, "vibro-15", 1000 + id, "CRITICAL", "CRITICAL", 1.8f, "tamper", 0.9f, true, "msg $id", false)
    private val status = DeviceStatusReport("CRITICAL", 1.8f, "tamper", true, listOf("X > 10"), 0, 2000)

    @Test
    fun firebaseUsesSinglePatchWithEventKeysAndStatus() = runTest {
        // CloudConfig вважає хост Firebase лише за доменом, тому підміняємо режим вручну
        val config = CloudConfig(CloudConfig.Mode.FIREBASE, server.url("/").toString(), "devices/vibro-15/readings.json", "", "vibro-15")
        server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

        RetrofitEventUploader(config).uploadBatch(listOf(report(41), report(42)), status)

        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/devices/vibro-15.json", request.path)
        val body = JsonParser.parseString(request.body.readUtf8()).asJsonObject
        assertTrue(body.has("events/evt_000041"))
        assertTrue(body.has("events/evt_000042"))
        assertEquals("CRITICAL", body.getAsJsonObject("status").get("status").asString)
        assertEquals(42, body.getAsJsonObject("events/evt_000042").get("localId").asInt)
    }

    @Test
    fun restApiGetsPostWithEventsArray() = runTest {
        val config = CloudConfig(CloudConfig.Mode.MOCK_REST, server.url("/").toString(), "posts", "", "vibro-15")
        server.enqueue(MockResponse().setResponseCode(201).setBody("{\"id\":101}"))

        RetrofitEventUploader(config).uploadBatch(listOf(report(1)), null)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/posts", request.path)
        val body = JsonParser.parseString(request.body.readUtf8()).asJsonObject
        assertEquals(1, body.getAsJsonArray("events").size())
        assertEquals("vibro-15", body.get("deviceId").asString)
    }

    @Test(expected = IOException::class)
    fun httpErrorThrows() = runTest {
        val config = CloudConfig(CloudConfig.Mode.MOCK_REST, server.url("/").toString(), "posts", "", "vibro-15")
        server.enqueue(MockResponse().setResponseCode(503))
        RetrofitEventUploader(config).uploadBatch(listOf(report(1)), null)
    }
}
