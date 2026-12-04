package com.nathargo.caloriefit.ui.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.nathargo.caloriefit.CalorieFitApplication
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.data.hc.OriginReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit

data class SourcesUiState(
    val sdkStatus: Int = 0,
    val isAvailable: Boolean = false,
    val hasPermissions: Boolean = false,
    val loading: Boolean = false,
    val cartography: List<OriginReport> = emptyList(),
    val stepsAggregate: Long? = null,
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
                val since = Instant.now().minus(30, ChronoUnit.DAYS)
                val cartography = manager.readOriginCartography(since)
                val steps = manager.readStepsAggregate(since)
                _uiState.update {
                    it.copy(
                        loading = false,
                        cartography = cartography,
                        stepsAggregate = steps,
                        message = if (cartography.isEmpty()) {
                            "Aucun enregistrement Health Connect sur les 30 derniers jours."
                        } else {
                            null
                        },
                    )
                }
            } catch (e: SecurityException) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        hasPermissions = false,
                        message = "Permissions Health Connect manquantes : appuyez sur « Accorder les permissions ».",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loading = false, message = "Erreur de lecture Health Connect : ${e.message}")
                }
            }
        }
    }

    fun insertStepsProbe() {
        if (!manager.isAvailable) return
        viewModelScope.launch {
            try {
                manager.insertStepsProbe()
                refresh()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(message = "Échec du test de pas : ${e.message}")
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CalorieFitApplication
                SourcesViewModel(app.healthConnectManager)
            }
        }
    }
}
