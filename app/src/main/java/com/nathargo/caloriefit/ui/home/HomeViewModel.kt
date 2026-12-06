package com.nathargo.caloriefit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nathargo.caloriefit.CalorieFitApplication
import com.nathargo.caloriefit.data.hc.DailyTotal
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.data.hc.SessionDetail
import com.nathargo.caloriefit.data.profile.ProfileStore
import com.nathargo.caloriefit.domain.BmrCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.ZoneId

data class HomeUiState(
    val loading: Boolean = false,
    val today: DailyTotal? = null,
    val sessionsToday: List<SessionDetail> = emptyList(),
    val bmrKcalPerDay: Double? = null,
    val message: String? = null,
)

class HomeViewModel(
    private val manager: HealthConnectManager,
    private val profileStore: ProfileStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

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
                if (!manager.hasReadPermissions(granted)) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            message = "Permissions Health Connect incomplètes — accordez-les dans l'onglet Sources.",
                        )
                    }
                    return@launch
                }
                val startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
                val result = withTimeoutOrNull(READ_TIMEOUT_MS) {
                    val today = manager.readDailyTotals(startOfToday).firstOrNull()
                    val sessions = manager.readSessionDetails(startOfToday)
                    val profile = profileStore.load()
                    val bmr = profile?.let { BmrCalculator.bmr(it) }
                    Triple(today, sessions, bmr)
                }
                if (result == null) {
                    _uiState.update {
                        it.copy(loading = false, message = "Lecture trop longue — réessayez.")
                    }
                } else {
                    val (today, sessions, bmr) = result
                    _uiState.update {
                        it.copy(
                            loading = false,
                            today = today,
                            sessionsToday = sessions,
                            bmrKcalPerDay = bmr,
                            message = null,
                        )
                    }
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
                HomeViewModel(app.healthConnectManager, app.profileStore)
            }
        }
    }
}
