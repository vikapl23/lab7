package com.lab.vibrationanalyzer.data.remote.source

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.lab.vibrationanalyzer.BuildConfig
import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.data.remote.CloudConfig
import com.lab.vibrationanalyzer.data.remote.api.CloudApi
import com.lab.vibrationanalyzer.domain.model.DeviceStatusReport
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * ЛР7. Відправка журналу подій у хмару (Retrofit + Gson).
 *
 * Firebase: ОДИН запит PATCH на devices/<id>.json з тілом
 * ```
 * {
 *   "events/evt_000041": { …подія 41… },
 *   "events/evt_000042": { …подія 42… },
 *   "status": { "status": "CRITICAL", "rms": 1.8, … }
 * }
 * ```
 * Це «multi-path update» Firebase: усі шляхи записуються атомарно (або всі, або жоден).
 * Ключ події = її id у локальній БД, тому повторна відправка тієї самої пачки (якщо відповідь
 * загубилась і ми не встигли позначити synced) просто перезапише ті самі вузли — без дублікатів.
 *
 * Інші REST API (JSONPlaceholder, свій сервер): POST {"deviceId":…, "events":[…], "status":{…}}.
 */
class RetrofitEventUploader(
    private val config: CloudConfig,
    client: OkHttpClient? = null
) : IEventUploader {

    private val gson = Gson()

    override val backendName: String get() = config.mode.title
    override val endpoint: String get() = config.baseUrl + config.devicePath

    private val http = client ?: OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor { message ->
                AppLog.d(TAG, message.replace(AUTH_REGEX, "auth=***"))
            }.apply { level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE }
        )
        .build()

    private val api: CloudApi = Retrofit.Builder()
        .baseUrl(config.baseUrl)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(CloudApi::class.java)

    override suspend fun uploadBatch(events: List<EventReport>, status: DeviceStatusReport?) =
        withContext(Dispatchers.IO) {
            val response = if (config.mode == CloudConfig.Mode.FIREBASE) {
                api.patchJson(config.devicePath, config.queryParams, firebaseBody(events, status))
            } else {
                api.postJson(config.devicePath, config.queryParams, restBody(events, status))
            }
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code()} ${response.message()}".trim())
            }
        }

    /** Тіло multi-path PATCH для Firebase. */
    fun firebaseBody(events: List<EventReport>, status: DeviceStatusReport?): JsonObject = JsonObject().apply {
        events.forEach { add("events/${it.key}", gson.toJsonTree(it)) }
        if (status != null) add("status", gson.toJsonTree(status))
    }

    /** Тіло POST для звичайного REST API. */
    fun restBody(events: List<EventReport>, status: DeviceStatusReport?): JsonObject = JsonObject().apply {
        addProperty("deviceId", config.deviceId)
        add("events", JsonArray().apply { events.forEach { add(gson.toJsonTree(it)) } })
        if (status != null) add("status", gson.toJsonTree(status))
    }

    private companion object {
        const val TAG = "EVENT_SYNC_HTTP"
        val AUTH_REGEX = Regex("auth=[^&\\s]+")
    }
}
