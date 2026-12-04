package com.nathargo.caloriefit.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nathargo.caloriefit.CalorieFitApplication
import com.nathargo.caloriefit.data.hc.DailyTotal
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.data.hc.SessionInfo
import com.nathargo.caloriefit.data.profile.ProfileStore
import com.nathargo.caloriefit.data.security.SecureStore
import com.nathargo.caloriefit.domain.ActivityCalorieCalculator
import com.nathargo.caloriefit.domain.BmrCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

data class SessionRow(
    val info: SessionInfo,
    val durationMinutes: Long,
    val met: Double,
    val estimatedNetKcal: Double?,
    val hcKcal: Double?,
)

data class HistoryUiState(
    val loading: Boolean = false,
    val bmrKcalPerDay: Double? = null,
    val bmrMethod: String? = null,
    val hcBmrKcalPerDay: Double? = null,
    val weightUsedKg: Double? = null,
    val dailyTotals: List<DailyTotal> = emptyList(),
    val sessionRows: List<SessionRow> = emptyList(),
    val message: String? = null,
)

class HistoryViewModel(
    private val manager: HealthConnectManager,
    profileStore: ProfileStore,
) : ViewModel() {

    private val store = profileStore

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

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
                val since = Instant.now().minus(30, ChronoUnit.DAYS)
                val daily = manager.readDailyTotals(since)
                val sessions = manager.readSessions(since)
                val segments = manager.readActiveCalorieSegments(since)
                val hcBmr = manager.readLatestBmr(since)
                val profile = store.load()
                val weight = profile?.weightKg ?: manager.readLatestWeight(since)
                val bmr = profile?.let { BmrCalculator.bmr(it) } ?: hcBmr
                val bmrMethod = profile?.let { BmrCalculator.methodFor(it) }

                val rows = sessions.map { info ->
                    val hours = Duration.between(info.startTime, info.endTime).toMillis() / 3_600_000.0
                    val met = ActivityCalorieCalculator.metFor(info.exerciseType)
                    val estimate = if (weight != null && bmr != null && hours > 0.0) {
                        ActivityCalorieCalculator.netKcal(met, weight, hours, bmr)
                    } else {
                        null
                    }
                    val hc = segments
                        .filter { segment ->
                            !segment.startTime.isBefore(info.startTime) &&
                                !segment.endTime.isAfter(info.endTime)
                        }
                        .sumOf { it.kcal }
                    SessionRow(
                        info = info,
                        durationMinutes = (hours * 60).toLong(),
                        met = met,
                        estimatedNetKcal = estimate,
                        hcKcal = hc.takeIf { it > 0.0 },
                    )
                }

                _uiState.update {
                    it.copy(
                        loading = false,
                        bmrKcalPerDay = bmr,
                        bmrMethod = bmrMethod,
                        hcBmrKcalPerDay = hcBmr,
                        weightUsedKg = weight,
                        dailyTotals = daily,
                        sessionRows = rows,
                        message = if (daily.isEmpty() && sessions.isEmpty()) {
                            "Aucune donnée sur les 30 derniers jours. Vérifiez la synchro Decathlon → Google → Health Connect puis attendez quelques minutes."
                        } else {
                            null
                        },
                    )
                }
            } catch (e: SecurityException) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        message = "Permissions de lecture manquantes : accordez-les dans l'écran Sources.",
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
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CalorieFitApplication
                HistoryViewModel(app.healthConnectManager, app.profileStore)
            }
        }
    }
}
