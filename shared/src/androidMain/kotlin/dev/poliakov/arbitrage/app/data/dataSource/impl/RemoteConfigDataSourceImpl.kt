package dev.poliakov.arbitrage.app.data.dataSource.impl

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import dev.poliakov.arbitrage.app.data.dataSource.RemoteConfigDataSource
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json

class RemoteConfigDataSourceImpl : RemoteConfigDataSource {

    private val remoteConfig = FirebaseRemoteConfig.getInstance()
    private val json: Json
        get() = Json { ignoreUnknownKeys = true }

    override suspend fun initialize(): Boolean {
        val configSettings = FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(60)
            .build()

        remoteConfig.setConfigSettingsAsync(configSettings)
        remoteConfig.setDefaultsAsync(
            mapOf(
                "is_demo_enabled" to """{"v1.2.0+shared.1.3.0": true}""",
                "lbank_mistakes" to "{}",
                "mexc_mistakes" to "{}"
            )
        )

        return remoteConfig.fetchAndActivate().await()
    }

    override fun getDemoEnabledList(): Map<String, Boolean> {
        val raw = remoteConfig.getString("is_demo_enabled")
        return json.decodeFromString(raw)
    }

    override fun getLbankApiMistakes(): Map<String, String> {
        val raw = remoteConfig.getString("lbank_mistakes")
        return json.decodeFromString(raw)
    }

    override fun getMexcApiMistakes(): Map<String, String> {
        val raw = remoteConfig.getString("mexc_mistakes")
        return json.decodeFromString(raw)
    }
}
