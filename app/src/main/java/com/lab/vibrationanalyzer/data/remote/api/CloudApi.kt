package com.lab.vibrationanalyzer.data.remote.api


import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.lab.vibrationanalyzer.domain.model.SensorData
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.QueryMap
import retrofit2.http.Url

/**
 * ЛР3. Опис REST API для Retrofit. Retrofit сам генерує реалізацію цього інтерфейсу:
 * перетворює SensorData на JSON (Gson), відправляє POST і розбирає відповідь.
 *
 * suspend — запит виконується в корутині і не блокує UI-потік.
 */
interface CloudApi {

    /**
     * POST <baseUrl>/<path>?auth=...
     * Тіло — JSON із SensorData. Відповідь — довільний JSON:
     * Firebase повертає {"name": "-NxA..."}, JSONPlaceholder — {"id": 101, ...}.
     */
    @POST
    suspend fun postReading(
        @Url path: String,
        @QueryMap query: Map<String, String>,
        @Body data: SensorData
    ): Response<JsonElement>

    /**
     * ЛР7. PATCH <baseUrl>/devices/<id>.json — multi-path update Firebase:
     * одним запитом записує пачку подій журналу і вузол status.
     * Тіло — JsonObject (а не Map<String, Any>), щоб Retrofit не спіткнувся об wildcard-тип Kotlin.
     */
    @PATCH
    suspend fun patchJson(
        @Url path: String,
        @QueryMap query: Map<String, String>,
        @Body body: JsonObject
    ): Response<JsonElement>

    /** ЛР7. POST довільного JSON (журнал подій для не-Firebase REST API). */
    @POST
    suspend fun postJson(
        @Url path: String,
        @QueryMap query: Map<String, String>,
        @Body body: JsonObject
    ): Response<JsonElement>
}
