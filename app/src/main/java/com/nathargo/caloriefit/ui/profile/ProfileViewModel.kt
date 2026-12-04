package com.nathargo.caloriefit.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nathargo.caloriefit.CalorieFitApplication
import com.nathargo.caloriefit.data.hc.HealthConnectManager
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
import java.time.temporal.ChronoUnit

data class ProfileUiState(
    val sex: Sex = Sex.MALE,
    val ageText: String = "",
    val heightText: String = "",
    val weightText: String = "",
    val bodyFatText: String = "",
    val loaded: Boolean = false,
    val bmrKcalPerDay: Double? = null,
    val bmrMethod: String? = null,
    val hcBmrKcalPerDay: Double? = null,
    val hcWeightKg: Double? = null,
    val message: String? = null,
)

class ProfileViewModel(
    private val profileStore: ProfileStore,
    private val manager: HealthConnectManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        val profile = profileStore.load()
        _uiState.update { state ->
            state.copy(
                sex = profile?.sex ?: Sex.MALE,
                ageText = profile?.ageYears?.toString() ?: "",
                heightText = profile?.heightCm?.toString() ?: "",
                weightText = profile?.weightKg?.toString() ?: "",
                bodyFatText = profile?.bodyFatPercent?.toString() ?: "",
                loaded = profile != null,
            )
        }
        recompute()
        readHealthConnectValues()
    }

    fun onSexChange(sex: Sex) {
        _uiState.update { it.copy(sex = sex) }
        recompute()
    }

    fun onFieldChange(field: String, value: String) {
        _uiState.update { state ->
            when (field) {
                FIELD_AGE -> state.copy(ageText = value)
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
        val age = state.ageText.toIntOrNull()
        val height = state.heightText.toDoubleOrNull()
        val weight = state.weightText.toDoubleOrNull()
        val bodyFat = state.bodyFatText.toDoubleOrNull()

        val validationError = validate(age, height, weight, bodyFat)
        if (validationError != null) {
            _uiState.update { it.copy(message = validationError) }
            return
        }

        val profile = UserProfile(
            sex = state.sex,
            ageYears = age ?: 0,
            heightCm = height ?: 0.0,
            weightKg = weight ?: 0.0,
            bodyFatPercent = bodyFat,
        )
        runCatching { profileStore.save(profile) }
            .onSuccess {
                _uiState.update { it.copy(message = "Profil enregistré (chiffré sur l'appareil).") }
                recompute()
            }
            .onFailure { error ->
                _uiState.update { it.copy(message = "Échec de l'enregistrement chiffré : ${error.message}") }
            }
    }

    private fun validate(age: Int?, height: Double?, weight: Double?, bodyFat: Double?): String? = when {
        age == null || age !in 10..100 -> "Âge invalide (10 à 100 ans)."
        height == null || height !in 100.0..250.0 -> "Taille invalide (100 à 250 cm)."
        weight == null || weight !in 25.0..300.0 -> "Poids invalide (25 à 300 kg)."
        bodyFat != null && bodyFat !in 3.0..60.0 ->
            "Avertissement : % MG hors 3–60 % — il sera ignoré (CDC §5), BMR calculé par Mifflin-St Jeor."
        else -> null
    }

    private fun recompute() {
        val state = _uiState.value
        val age = state.ageText.toIntOrNull()
        val height = state.heightText.toDoubleOrNull()
        val weight = state.weightText.toDoubleOrNull()
        val bodyFat = state.bodyFatText.toDoubleOrNull()
        if (age != null && height != null && weight != null) {
            val profile = UserProfile(state.sex, age, height, weight, bodyFat)
            _uiState.update {
                it.copy(
                    bmrKcalPerDay = BmrCalculator.bmr(profile),
                    bmrMethod = BmrCalculator.methodFor(profile),
                )
            }
        } else {
            _uiState.update { it.copy(bmrKcalPerDay = null, bmrMethod = null) }
        }
    }

    private fun readHealthConnectValues() {
        if (!manager.isAvailable) return
        viewModelScope.launch {
            try {
                val since = Instant.now().minus(90, ChronoUnit.DAYS)
                val weight = manager.readLatestWeight(since)
                val bmr = manager.readLatestBmr(since)
                _uiState.update {
                    it.copy(hcWeightKg = weight, hcBmrKcalPerDay = bmr)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Lecture Health Connect impossible : ${e.message}") }
            }
        }
    }

    companion object {
        const val FIELD_AGE = "age"
        const val FIELD_HEIGHT = "height"
        const val FIELD_WEIGHT = "weight"
        const val FIELD_BODY_FAT = "bodyFat"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CalorieFitApplication
                ProfileViewModel(app.profileStore, app.healthConnectManager)
            }
        }
    }
}
