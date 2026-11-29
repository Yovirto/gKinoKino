package com.example.data.model

data class MovieItem(
    val id: Long,
    val title: String,
    val originalTitle: String?,
    val year: Int?,
    val rating: Double?,
    val posterUrl: String?,
)

data class PlayerProvider(
    val type: String,
    val iframeUrl: String?,
    val translationsCount: Int,
    val firstQuality: String?,
    val firstTranslationName: String?,
    val isAvailable: Boolean = !iframeUrl.isNullOrBlank(),
    val statusError: String? = null,
)
