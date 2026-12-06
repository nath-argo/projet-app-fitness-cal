package com.nathargo.caloriefit.ui.activities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nathargo.caloriefit.CalorieFitApplication
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.data.hc.SessionDetail
import com.nathargo.caloriefit.data.profile.ProfileStore
import com.nathargo.caloriefit.domain.ActivityCalorieCalculator
import com.nathargo.caloriefit.domain.BmrCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

data class SessionRow(
    val detail: SessionDetail,
    val durationMinutes: Long,
    val met: Double,
    val kcalBrut: Double?,
    val kcalNet: Double?,
    val hcKcal: Double?,
)

data class ActivitiesUiState(
    val loading: Boolean = false,
    val hasPermissions: Boolean = false,
    val sessionRows: List<SessionRow> = emptyList(),
    val weightUsedKg: Double? = null,
    val bmrKcalPerDay: Double? = null,
    val message: String? = null,
)

class ActivitiesViewModel(
    private val manager: HealthConnectManager,
    private val profileStore: ProfileStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivitiesUiState())
    val uiState: StateFlow<ActivitiesUiState> = _uiState.asStateFlow()

    init {
        refresh()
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
                            message = "Permissions Health Connect incomplètes — accordez-les dans l'onglet Sources.",
                        )
                    }
                    return@launch
                }
                val since = Instant.now().minus(30, ChronoUnit.DAYS)
                val result = withTimeoutOrNull(READ_TIMEOUT_MS) {
                    val details = manager.readSessionDetails(since)
                    val segments = manager.readActiveCalorieSegments(since)
                    val profile = profileStore.load()
                    val weight = profile?.weightKg?.takeIf { it > 0.0 }
                        ?: manager.readLatestWeight(since)
                    val bmr = profile?.let { BmrCalculator.bmr(it) }
                    Triple(details, segments, Pair(weight, bmr))
                }
                if (result == null) {
                    _uiState.update {
                        it.copy(loading = false, message = "Lecture trop longue — réessayez.")
                    }
                } else {
                    val (details, segments, weightAndBmr) = result
                    val (weight, bmr) = weightAndBmr
                    val rows = details.map { info ->
                        val hours = Duration.between(info.startTime, info.endTime).toMillis() / 3_600_000.0
                        val met = ActivityCalorieCalculator.metFor(info.exerciseType)
                        val brut = if (weight != null && hours > 0.0) met * weight * hours else null
                        val net = if (brut != null && bmr != null) brut - bmr / 24.0 * hours else null
                        val hc = segments
                            .filter { segment ->
                                !segment.startTime.isBefore(info.startTime) &&
                                    !segment.endTime.isAfter(info.endTime)
                            }
                            .sumOf { it.kcal }
                        SessionRow(
                            detail = info,
                            durationMinutes = (hours * 60).toLong(),
                            met = met,
                            kcalBrut = brut,
                            kcalNet = net,
                            hcKcal = hc.takeIf { it > 0.0 },
                        )
                    }
                    _uiState.update {
                        it.copy(
                            loading = false,
                            sessionRows = rows,
                            weightUsedKg = weight,
                            bmrKcalPerDay = bmr,
                            message = if (rows.isEmpty()) {
                                "Aucune activité sur les 30 derniers jours (Decathlon → Google → Health Connect)."
                            } else {
                                null
                            },
                        )
                    }
                }
            } catch (e: SecurityException) {
                _uiState.update {
                    it.copy(loading = false, hasPermissions = false, message = "Permissions Health Connect manquantes.")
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
                ActivitiesViewModel(app.healthConnectManager, app.profileStore)
            }
        }
    }
}
