package com.example.ui.watch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.PlayerProvider
import com.example.ui.theme.KinoAccent
import com.example.ui.theme.KinoAccentSoft
import com.example.ui.theme.KinoBackground
import com.example.ui.theme.KinoGold
import com.example.ui.theme.KinoOutline
import com.example.ui.theme.KinoSurface
import com.example.ui.theme.KinoSurfaceElevated
import com.example.ui.theme.KinoSurfaceMuted
import com.example.ui.theme.KinoTextMuted
import com.example.ui.theme.KinoTextPrimary
import com.example.ui.theme.KinoTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchScreen(
    kpId: Long,
    movieTitle: String,
    movieYear: Int?,
    movieRating: String?,
    posterUrl: String?,
    viewModel: WatchViewModel,
    onBack: () -> Unit,
    onOpenPlayer: (providerType: String, iframeUrl: String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is WatchNavEvent.OpenPlayer -> {
                    onOpenPlayer(event.providerType, event.iframeUrl)
                }

                is WatchNavEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    Scaffold(
        containerColor = KinoBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.watch_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = KinoTextPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("watch_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = KinoTextPrimary,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::loadProviders,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("watch_refresh_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.retry_button),
                            tint = KinoTextSecondary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = KinoBackground,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
            ) {
                MovieSummaryHeader(
                    kpId = kpId,
                    title = movieTitle,
                    year = movieYear,
                    rating = movieRating,
                    posterUrl = posterUrl,
                )

                when (val state = uiState) {
                    is WatchUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = KinoAccent)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.watch_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KinoTextSecondary,
                                )
                            }
                        }
                    }

                    is WatchUiState.Empty -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.watch_empty),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KinoTextSecondary,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = viewModel::loadProviders,
                                    colors = ButtonDefaults.buttonColors(containerColor = KinoAccent),
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text(stringResource(R.string.retry_button))
                                }
                            }
                        }
                    }

                    is WatchUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = KinoAccent,
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = KinoTextPrimary,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = viewModel::loadProviders,
                                    colors = ButtonDefaults.buttonColors(containerColor = KinoAccent),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("watch_retry_button"),
                                ) {
                                    Text(stringResource(R.string.retry_button))
                                }
                            }
                        }
                    }

                    is WatchUiState.Ready -> {
                        Text(
                            text = stringResource(R.string.watch_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = KinoTextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("providers_list"),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = state.providers,
                                key = { it.type },
                            ) { provider ->
                                ProviderCard(
                                    provider = provider,
                                    isOpening = state.tappingProviderType.equals(
                                        provider.type,
                                        ignoreCase = true,
                                    ),
                                    isBusy = state.tappingProviderType != null,
                                    onSelect = { viewModel.onProviderSelected(provider.type) },
                                    onRetry = { viewModel.retryProvider(provider.type) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MovieSummaryHeader(
    kpId: Long,
    title: String,
    year: Int?,
    rating: String?,
    posterUrl: String?,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = KinoSurface),
        border = BorderStroke(1.dp, KinoOutline),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(KinoSurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                if (!posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Movie,
                        contentDescription = null,
                        tint = KinoTextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.ifBlank { "Фильм #$kpId" },
                    style = MaterialTheme.typography.titleLarge,
                    color = KinoTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))

                val metaParts = buildList {
                    if (year != null) add(year.toString())
                    if (!rating.isNullOrBlank()) add("⭐ $rating")
                    add("KP $kpId")
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = KinoTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ProviderCard(
    provider: PlayerProvider,
    isOpening: Boolean,
    isBusy: Boolean,
    onSelect: () -> Unit,
    onRetry: () -> Unit,
) {
    val containerColor = if (provider.isAvailable) KinoSurface else KinoSurfaceMuted
    val contentAlpha = if (provider.isAvailable) 1f else 0.55f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (provider.isAvailable && !isBusy) {
                    Modifier.clickable(onClick = onSelect)
                } else {
                    Modifier
                }
            )
            .testTag("provider_card_${provider.type}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = 1.dp,
            color = if (provider.isAvailable) KinoOutline else KinoSurfaceElevated,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .alpha(contentAlpha),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (provider.isAvailable) KinoAccentSoft else KinoSurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tv,
                    contentDescription = null,
                    tint = if (provider.isAvailable) KinoAccent else KinoTextMuted,
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = provider.type,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinoTextPrimary,
                    )

                    provider.firstQuality?.let { quality ->
                        Surface(
                            color = KinoSurfaceElevated,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, KinoOutline),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HighQuality,
                                    contentDescription = null,
                                    tint = KinoGold,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = quality,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinoTextPrimary,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (provider.isAvailable) {
                    val voicesLabel = if (provider.translationsCount > 0) {
                        stringResource(R.string.provider_voices_count, provider.translationsCount)
                    } else {
                        stringResource(R.string.provider_default_voice)
                    }
                    val subtitle = buildList {
                        add(voicesLabel)
                        provider.firstTranslationName?.let { add(it) }
                    }.joinToString(" · ")
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KinoTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = provider.statusError ?: stringResource(R.string.provider_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = KinoTextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (provider.isAvailable) {
                if (isOpening) {
                    CircularProgressIndicator(
                        color = KinoAccent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(KinoAccent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Смотреть через ${provider.type}",
                            tint = KinoTextPrimary,
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onRetry,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, KinoOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("provider_retry_${provider.type}"),
                ) {
                    Text(
                        text = stringResource(R.string.retry_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = KinoTextPrimary,
                    )
                }
            }
        }
    }
}
