package com.nathargo.caloriefit.ui.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nathargo.caloriefit.CalorieFitApplication
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.data.hc.OriginReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.temporal.ChronoUnit

data class SourcesUiState(
    val sdkStatus: Int = 0,
    val isAvailable: Boolean = false,
    val hasPermissions: Boolean = false,
    val loading: Boolean = false,
    val cartography: List<OriginReport> = emptyList(),
    val message: String? = null,
)

class SourcesViewModel(private val manager: HealthConnectManager) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SourcesUiState(sdkStatus = manager.sdkStatus, isAvailable = manager.isAvailable)
    )
    val uiState: StateFlow<SourcesUiState> = _uiState.asStateFlow()

    fun onPermissionsResult(granted: Set<String>) {
        val hasRead = manager.hasReadPermissions(granted)
        _uiState.update { it.copy(hasPermissions = hasRead) }
        if (hasRead) refresh()
    }

    fun refresh() {
        if (!manager.isAvailable) {
            _uiState.update {
                it.copy(loading = false, message = "Health Connect n'est pas disponible sur cet appareil.")
            }
            return
        }
        _uiState.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            try {
                val granted = manager.currentGrantedPermissions()
                val hasRead = manager.hasReadPermissions(granted)
                _uiState.update { it.copy(hasPermissions = hasRead) }
                if (!hasRead) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            message = "Certaines permissions de lecture ne sont pas accordées : " +
                                "appuyez sur « Accorder » puis cochez toutes les données.",
                        )
                    }
                    return@launch
                }
                val since = Instant.now().minus(30, ChronoUnit.DAYS)
                val cartography = withTimeoutOrNull(READ_TIMEOUT_MS) {
                    manager.readOriginCartography(since)
                }
                if (cartography == null) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            message = "Lecture trop longue : abandon après ${READ_TIMEOUT_MS / 1000} s. Réessayez.",
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            cartography = cartography,
                            message = if (cartography.isEmpty()) {
                                "Aucun enregistrement Health Connect sur les 30 derniers jours."
                            } else {
                                null
                            },
                        )
                    }
                }
            } catch (e: SecurityException) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        hasPermissions = false,
                        message = "Permissions Health Connect manquantes : appuyez sur « Accorder ».",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loading = false, message = "Erreur de lecture Health Connect : ${e.message}")
                }
            }
        }
    }

    companion object {
        const val READ_TIMEOUT_MS = 45_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CalorieFitApplication
                SourcesViewModel(app.healthConnectManager)
            }
        }
    }
}
