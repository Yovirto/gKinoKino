package com.example.ui.watch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.KinoRepository
import com.example.data.model.PlayerProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WatchUiState {
    data object Loading : WatchUiState
    data class Ready(
        val providers: List<PlayerProvider>,
        val tappingProviderType: String? = null,
    ) : WatchUiState

    data object Empty : WatchUiState
    data class Error(val message: String) : WatchUiState
}

sealed interface WatchNavEvent {
    data class OpenPlayer(
        val providerType: String,
        val iframeUrl: String,
    ) : WatchNavEvent

    data class ShowMessage(val message: String) : WatchNavEvent
}

class WatchViewModel(
    private val kpId: Long,
    private val repository: KinoRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<WatchUiState>(WatchUiState.Loading)
    val uiState: StateFlow<WatchUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<WatchNavEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<WatchNavEvent> = _events.asSharedFlow()

    init {
        loadProviders()
    }

    fun loadProviders() {
        viewModelScope.launch {
            _uiState.value = WatchUiState.Loading
            try {
                val providers = repository.fetchFreshPlayers(kpId)
                _uiState.value = if (providers.isEmpty()) {
                    WatchUiState.Empty
                } else {
                    WatchUiState.Ready(providers = providers)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.value = WatchUiState.Error(
                    t.message?.takeIf { it.isNotBlank() } ?: "Не удалось загрузить провайдеров"
                )
            }
        }
    }

    /**
     * Always performs a brand-new Players API request on tap so the iframeUrl
     * passed to PlayerScreen is never stale or cached.
     */
    fun onProviderSelected(providerType: String) {
        val currentState = _uiState.value as? WatchUiState.Ready ?: return
        if (currentState.tappingProviderType != null) return

        viewModelScope.launch {
            _uiState.value = currentState.copy(tappingProviderType = providerType)
            try {
                val freshProviders = repository.fetchFreshPlayers(kpId)
                val matched = freshProviders.firstOrNull {
                    it.type.equals(providerType, ignoreCase = true)
                }
                val freshUrl = matched?.iframeUrl?.takeIf { it.isNotBlank() }

                if (freshUrl != null) {
                    _uiState.value = WatchUiState.Ready(
                        providers = freshProviders,
                        tappingProviderType = null,
                    )
                    _events.emit(
                        WatchNavEvent.OpenPlayer(
                            providerType = matched.type,
                            iframeUrl = freshUrl,
                        )
                    )
                } else {
                    val updatedList = if (freshProviders.isNotEmpty()) {
                        freshProviders.map { p ->
                            if (p.type.equals(providerType, ignoreCase = true)) {
                                p.copy(
                                    isAvailable = false,
                                    statusError = "Временно недоступен",
                                )
                            } else {
                                p
                            }
                        }
                    } else {
                        markUnavailable(currentState.providers, providerType)
                    }
                    _uiState.value = WatchUiState.Ready(providers = updatedList)
                    _events.emit(WatchNavEvent.ShowMessage("Провайдер $providerType временно недоступен"))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val updatedList = markUnavailable(currentState.providers, providerType)
                _uiState.value = WatchUiState.Ready(providers = updatedList)
                _events.emit(WatchNavEvent.ShowMessage("Провайдер $providerType временно недоступен"))
            }
        }
    }

    fun retryProvider(providerType: String) {
        onProviderSelected(providerType)
    }

    private fun markUnavailable(
        providers: List<PlayerProvider>,
        providerType: String,
    ): List<PlayerProvider> {
        return providers.map { provider ->
            if (provider.type.equals(providerType, ignoreCase = true)) {
                provider.copy(
                    isAvailable = false,
                    statusError = "Временно недоступен",
                )
            } else {
                provider
            }
        }
    }

    class Factory(
        private val kpId: Long,
        private val repository: KinoRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WatchViewModel(kpId, repository) as T
        }
    }
}
