package com.nathargo.caloriefit.domain

import java.time.LocalDate
import java.time.Period

enum class Sex { MALE, FEMALE }

data class UserProfile(
    val sex: Sex = Sex.MALE,
    val birthDate: LocalDate? = null,
    val manualAgeYears: Int? = null,
    val heightCm: Double = 0.0,
    val weightKg: Double = 0.0,
    val bodyFatPercent: Double? = null,
) {
    /** Âge automatiquement calculé et actualisé depuis la date de naissance si elle est connue. */
    val effectiveAge: Int?
        get() = birthDate?.let { Period.between(it, LocalDate.now()).years } ?: manualAgeYears
}
