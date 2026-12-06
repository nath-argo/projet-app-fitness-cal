package com.nathargo.caloriefit.ui.body

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nathargo.caloriefit.CalorieFitApplication
import com.nathargo.caloriefit.data.hc.BodyFatSample
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.data.hc.WeightSample
import com.nathargo.caloriefit.data.profile.ProfileStore
import com.nathargo.caloriefit.domain.BmrCalculator
import com.nathargo.caloriefit.domain.Sex
import com.nathargo.caloriefit.domain.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class BodyUiState(
    val sex: Sex = Sex.MALE,
    val birthDateText: String = "",
    val heightText: String = "",
    val weightText: String = "",
    val bodyFatText: String = "",
    val ageYears: Int? = null,
    val bmrKcalPerDay: Double? = null,
    val bmrMethod: String? = null,
    val hcBmrKcalPerDay: Double? = null,
    val weightHistory: List<WeightSample> = emptyList(),
    val bodyFatHistory: List<BodyFatSample> = emptyList(),
    val message: String? = null,
)

class BodyViewModel(
    private val profileStore: ProfileStore,
    private val manager: HealthConnectManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BodyUiState())
    val uiState: StateFlow<BodyUiState> = _uiState.asStateFlow()

    init {
        val profile = profileStore.load()
        _uiState.update { state ->
            state.copy(
                sex = profile?.sex ?: Sex.MALE,
                birthDateText = profile?.birthDate?.toString() ?: "",
                heightText = profile?.heightCm?.takeIf { it > 0.0 }?.toString() ?: "",
                weightText = profile?.weightKg?.takeIf { it > 0.0 }?.toString() ?: "",
                bodyFatText = profile?.bodyFatPercent?.toString() ?: "",
            )
        }
        recompute()
        readHealthConnectData()
    }

    fun onSexChange(sex: Sex) {
        _uiState.update { it.copy(sex = sex) }
        recompute()
    }

    fun onFieldChange(field: String, value: String) {
        _uiState.update { state ->
            when (field) {
                FIELD_BIRTH_DATE -> state.copy(birthDateText = value)
                FIELD_HEIGHT -> state.copy(heightText = value)
                FIELD_WEIGHT -> state.copy(weightText = value)
                FIELD_BODY_FAT -> state.copy(bodyFatText = value)
                else -> state
            }
        }
        recompute()
    }

    fun save() {
        val state = _uiState.value
        val birthDate = parseDate(state.birthDateText)
        val height = state.heightText.toDoubleOrNull()
        val weight = state.weightText.toDoubleOrNull()
        val bodyFat = state.bodyFatText.toDoubleOrNull()

        val error = validate(birthDate, height, weight, bodyFat)
        if (error != null) {
            _uiState.update { it.copy(message = error) }
            return
        }

        val profile = UserProfile(
            sex = state.sex,
            birthDate = birthDate,
            heightCm = height ?: 0.0,
            weightKg = weight ?: 0.0,
            bodyFatPercent = bodyFat,
        )
        runCatching { profileStore.save(profile) }
            .onSuccess {
                _uiState.update { it.copy(message = "Profil enregistré (chiffré sur l'appareil).") }
                recompute()
            }
            .onFailure { failure ->
                _uiState.update { it.copy(message = "Échec de l'enregistrement : ${failure.message}") }
            }
    }

    private fun parseDate(text: String): LocalDate? =
        if (text.isBlank()) null else runCatching { LocalDate.parse(text.trim()) }.getOrNull()

    private fun validate(birthDate: LocalDate?, height: Double?, weight: Double?, bodyFat: Double?): String? = when {
        birthDate == null && _uiState.value.birthDateText.isNotBlank() ->
            "Date de naissance invalide (format attendu : AAAA-MM-JJ)."
        birthDate != null && birthDate.isAfter(LocalDate.now().minusYears(10)) ->
            "Date de naissance improbable (moins de 10 ans)."
        height == null || height !in 100.0..250.0 -> "Taille invalide (100 à 250 cm)."
        weight == null || weight !in 25.0..300.0 -> "Poids invalide (25 à 300 kg)."
        bodyFat != null && bodyFat !in 3.0..60.0 ->
            "Avertissement : % MG hors 3–60 % — il sera ignoré (CDC §5), BMR par Mifflin-St Jeor."
        else -> null
    }

    private fun recompute() {
        val state = _uiState.value
        val birthDate = parseDate(state.birthDateText)
        val height = state.heightText.toDoubleOrNull()
        val weight = state.weightText.toDoubleOrNull()
        val bodyFat = state.bodyFatText.toDoubleOrNull()
        val age = birthDate?.let { java.time.Period.between(it, LocalDate.now()).years }

        if (height != null && weight != null) {
            val profile = UserProfile(
                sex = state.sex,
                birthDate = birthDate,
                heightCm = height,
                weightKg = weight,
                bodyFatPercent = bodyFat,
            )
            _uiState.update {
                it.copy(
                    ageYears = age,
                    bmrKcalPerDay = BmrCalculator.bmr(profile),
                    bmrMethod = BmrCalculator.methodFor(profile),
                )
            }
        } else {
            _uiState.update { it.copy(ageYears = age, bmrKcalPerDay = null, bmrMethod = null) }
        }
    }

    private fun readHealthConnectData() {
        if (!manager.isAvailable) return
        viewModelScope.launch {
            try {
                val granted = manager.currentGrantedPermissions()
                if (!manager.hasReadPermissions(granted)) return@launch
                val since = Instant.now().minus(90, ChronoUnit.DAYS)
                val bmr = manager.readLatestBmr(since)
                val weights = manager.readWeightHistory(since)
                val bodyFats = manager.readBodyFatHistory(since)
                _uiState.update {
                    it.copy(hcBmrKcalPerDay = bmr, weightHistory = weights, bodyFatHistory = bodyFats)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Lecture Health Connect impossible : ${e.message}") }
            }
        }
    }

    companion object {
        const val FIELD_BIRTH_DATE = "birthDate"
        const val FIELD_HEIGHT = "height"
        const val FIELD_WEIGHT = "weight"
        const val FIELD_BODY_FAT = "bodyFat"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CalorieFitApplication
                BodyViewModel(app.profileStore, app.healthConnectManager)
            }
        }
    }
}
