package com.lab.vibrationanalyzer.core.di

import android.content.Context
import com.lab.vibrationanalyzer.BuildConfig
import com.lab.vibrationanalyzer.core.logging.AppLog
import com.lab.vibrationanalyzer.data.device.system.NetworkMonitor
import com.lab.vibrationanalyzer.data.remote.CloudConfig
import com.lab.vibrationanalyzer.data.remote.source.FirebaseControlChannel
import com.lab.vibrationanalyzer.data.remote.source.FirebaseSdkCommandSource
import com.lab.vibrationanalyzer.data.remote.source.FirebaseSdkOptions
import com.lab.vibrationanalyzer.data.remote.source.ICloudCommandSource
import com.lab.vibrationanalyzer.data.remote.source.IEventUploader
import com.lab.vibrationanalyzer.data.remote.source.RetrofitCloudUploader
import com.lab.vibrationanalyzer.data.remote.source.RetrofitEventUploader
import com.lab.vibrationanalyzer.data.repository.CloudRepositoryImpl
import com.lab.vibrationanalyzer.data.repository.ControlRepositoryImpl
import com.lab.vibrationanalyzer.domain.device.INetworkMonitor
import com.lab.vibrationanalyzer.domain.model.ChannelMode
import com.lab.vibrationanalyzer.domain.repository.CloudRepository
import com.lab.vibrationanalyzer.domain.repository.ControlRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Хмара: ЛР3 (відправка відліків), ЛР4 (команди Cloud-to-Device), ЛР7 (журнал подій). */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /** Адреса хмари з local.properties (через BuildConfig), а не з коду. */
    @Provides
    @Singleton
    fun provideCloudConfig(): CloudConfig = try {
        CloudConfig.from(BuildConfig.CLOUD_URL, BuildConfig.CLOUD_AUTH, BuildConfig.DEVICE_ID)
    } catch (e: IllegalArgumentException) {
        AppLog.e("CLOUD_SYNC", "Некоректний cloud.url у local.properties", e)
        CloudConfig.from("", "", BuildConfig.DEVICE_ID)   // запасний варіант — тестовий REST API
    }

    @Provides
    @Singleton
    fun provideNetworkMonitor(@ApplicationContext context: Context): INetworkMonitor = NetworkMonitor(context)

    @Provides
    @Singleton
    fun provideCloudRepository(config: CloudConfig, network: INetworkMonitor): CloudRepository =
        CloudRepositoryImpl(
            uploader = RetrofitCloudUploader(config),
            network = network,
            deviceId = config.deviceId,
            usingMockApi = config.mode == CloudConfig.Mode.MOCK_REST,
            logcat = { AppLog.d("CLOUD_SYNC", it) }
        )

    @Provides
    @Singleton
    fun provideEventUploader(config: CloudConfig): IEventUploader = RetrofitEventUploader(config)

    /** Ключі Firebase SDK з google-services.json (gradle кладе їх у BuildConfig). */
    @Provides
    @Singleton
    fun provideFirebaseSdkOptions(config: CloudConfig): FirebaseSdkOptions = FirebaseSdkOptions(
        applicationId = BuildConfig.FIREBASE_APP_ID,
        apiKey = BuildConfig.FIREBASE_API_KEY,
        projectId = BuildConfig.FIREBASE_PROJECT_ID,
        databaseUrl = if (config.mode == CloudConfig.Mode.FIREBASE) config.baseUrl else BuildConfig.FIREBASE_DB_URL
    )

    /** Канал команд з Firebase (SDK → SSE → Polling), як у ЛР4. */
    @Provides
    @Singleton
    fun provideControlRepository(
        @ApplicationContext context: Context,
        config: CloudConfig,
        options: FirebaseSdkOptions
    ): ControlRepository {
        val sources = linkedMapOf<ChannelMode, ICloudCommandSource>()
        if (options.isComplete) {
            sources[ChannelMode.FIREBASE_SDK] = FirebaseSdkCommandSource(context, options, config.deviceId)
        }
        val restConfig = when {
            config.mode == CloudConfig.Mode.FIREBASE -> config
            options.databaseUrl.isNotBlank() -> runCatching {
                CloudConfig.from(options.databaseUrl, BuildConfig.CLOUD_AUTH, BuildConfig.DEVICE_ID)
            }.onFailure { AppLog.e("C2D", "некоректна адреса Firebase з google-services.json", it) }
                .getOrNull()?.takeIf { it.mode == CloudConfig.Mode.FIREBASE }
            else -> null
        }
        val channel = restConfig?.let { FirebaseControlChannel(it) }
        if (channel != null) {
            sources[ChannelMode.EVENT_DRIVEN] = channel.eventSource
            sources[ChannelMode.POLLING] = channel.pollingSource
        }
        return ControlRepositoryImpl(
            sources = sources,
            feedback = channel?.feedback,
            logcat = { AppLog.d("C2D", it) }
        )
    }
}
