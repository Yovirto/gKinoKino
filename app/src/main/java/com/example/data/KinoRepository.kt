package com.example.data

import com.example.data.model.MovieItem
import com.example.data.model.PlayerProvider
import com.example.data.network.KinopoiskSuggestApi
import com.example.data.network.PlayersApi

class KinoRepository(
    private val suggestApi: KinopoiskSuggestApi,
    private val playersApi: PlayersApi,
) {
    suspend fun searchMovies(query: String): List<MovieItem> {
        return suggestApi.search(query)
    }

    /**
     * Always fetches a fresh list of providers with short-lived iframe URLs.
     * Never cached between selection sessions.
     */
    suspend fun fetchFreshPlayers(kinopoiskId: Long): List<PlayerProvider> {
        return playersApi.fetchPlayers(kinopoiskId)
    }
}
