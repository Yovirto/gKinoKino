package com.example.data.network

import com.example.data.model.PlayerProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class PlayersApi(
    private val client: OkHttpClient,
    private val json: Json = NetworkConfig.json,
    private val baseUrl: String = "https://playcdnfb.top",
    private val delayFn: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
) {
    suspend fun fetchPlayers(kinopoiskId: Long): List<PlayerProvider> = withContext(Dispatchers.IO) {
        val url = baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("api/players")
            .addQueryParameter("kinopoisk", kinopoiskId.toString())
            .build()

        val request = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", NetworkConfig.MOBILE_USER_AGENT)
            .header("Accept", "*/*")
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .header("Origin", NetworkConfig.PLAYER_ORIGIN)
            .header("Referer", NetworkConfig.PLAYER_REFERER)
            .build()

        val bodyString = RetryExecutor.execute(delayFn = delayFn) {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw HttpStatusException(response.code, "Players API HTTP ${response.code}")
                }
                response.body?.string() ?: throw IOException("Empty players response body")
            }
        }

        val dto = try {
            json.decodeFromString(PlayersResponseDto.serializer(), bodyString)
        } catch (e: SerializationException) {
            throw IOException("Invalid players payload", e)
        }

        val rawList = dto.data ?: throw IOException("Missing data array in players payload")
        mapPlayers(rawList)
    }

    internal fun mapPlayers(rawList: List<PlayerProviderDto>): List<PlayerProvider> {
        return rawList.mapNotNull { providerDto ->
            val type = providerDto.type?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val resolvedIframeUrl = providerDto.iframeUrl?.trim()?.takeIf { it.isNotEmpty() }
                ?: providerDto.translations.firstNotNullOfOrNull {
                    it.iframeUrl?.trim()?.takeIf { url -> url.isNotEmpty() }
                }
            val firstQuality = providerDto.translations.firstNotNullOfOrNull {
                it.quality?.trim()?.takeIf { q -> q.isNotEmpty() }
            }
            val firstTranslationName = providerDto.translations.firstNotNullOfOrNull {
                it.name?.trim()?.takeIf { n -> n.isNotEmpty() }
            }

            PlayerProvider(
                type = type,
                iframeUrl = resolvedIframeUrl,
                translationsCount = providerDto.translations.size,
                firstQuality = firstQuality,
                firstTranslationName = firstTranslationName,
                isAvailable = !resolvedIframeUrl.isNullOrBlank(),
            )
        }
    }
}
