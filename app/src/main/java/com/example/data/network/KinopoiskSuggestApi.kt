package com.example.data.network

import com.example.data.model.MovieItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class KinopoiskSuggestApi(
    private val client: OkHttpClient,
    private val json: Json = NetworkConfig.json,
    private val baseUrl: String = "https://www.kinopoisk.ru",
    private val delayFn: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
) {
    suspend fun search(query: String): List<MovieItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        val url = baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("api/suggest/v2/")
            .addQueryParameter("query", trimmed)
            .build()

        val request = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", NetworkConfig.MOBILE_USER_AGENT)
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .header("Referer", "https://www.kinopoisk.ru/")
            .header("Origin", "https://www.kinopoisk.ru")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        val bodyString = RetryExecutor.execute(delayFn = delayFn) {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw HttpStatusException(response.code, "Kinopoisk suggest HTTP ${response.code}")
                }
                response.body?.string() ?: throw IOException("Empty response body")
            }
        }

        val dto = try {
            json.decodeFromString(SuggestResponseDto.serializer(), bodyString)
        } catch (e: SerializationException) {
            throw IOException("Invalid suggest payload", e)
        }

        mapSuggestResponse(dto)
    }

    internal fun mapSuggestResponse(dto: SuggestResponseDto): List<MovieItem> {
        val top = dto.suggest?.top ?: return emptyList()
        val orderedCandidates = buildList {
            top.topResult?.global?.let { add(it) }
            addAll(top.movies)
            addAll(top.series)
        }

        val seenIds = LinkedHashSet<Long>()
        val result = ArrayList<MovieItem>(orderedCandidates.size)

        for (candidate in orderedCandidates) {
            val id = candidate.id ?: continue
            val russianTitle = candidate.title?.russian?.trim()?.takeIf { it.isNotEmpty() }
            val originalTitle = candidate.title?.original?.trim()?.takeIf { it.isNotEmpty() }
            val displayTitle = russianTitle ?: originalTitle ?: continue

            if (!seenIds.add(id)) continue

            val posters = candidate.gallery?.posters
            val rawPosterUrl = posters?.kpVertical?.avatarsUrl?.takeIf { it.isNotBlank() }
                ?: posters?.hdVertical?.avatarsUrl?.takeIf { it.isNotBlank() }
                ?: posters?.kpVertical?.fallbackUrl?.takeIf { it.isNotBlank() }
                ?: posters?.hdVertical?.fallbackUrl?.takeIf { it.isNotBlank() }

            result.add(
                MovieItem(
                    id = id,
                    title = displayTitle,
                    originalTitle = originalTitle,
                    year = candidate.productionYear,
                    rating = candidate.rating?.kinopoisk?.value,
                    posterUrl = PosterUrlHelper.normalize(rawPosterUrl),
                )
            )
        }

        return result
    }
}
