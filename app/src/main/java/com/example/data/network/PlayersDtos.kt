package com.example.data.network

import kotlinx.serialization.Serializable

@Serializable
data class PlayersResponseDto(
    val data: List<PlayerProviderDto>? = null,
)

@Serializable
data class PlayerProviderDto(
    val type: String? = null,
    val iframeUrl: String? = null,
    val translations: List<TranslationDto> = emptyList(),
)

@Serializable
data class TranslationDto(
    val id: Long? = null,
    val name: String? = null,
    val quality: String? = null,
    val iframeUrl: String? = null,
)
