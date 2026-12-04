package com.nathargo.caloriefit.domain

enum class Sex { MALE, FEMALE }

data class UserProfile(
    val sex: Sex = Sex.MALE,
    val ageYears: Int = 40,
    val heightCm: Double = 175.0,
    val weightKg: Double = 75.0,
    val bodyFatPercent: Double? = null,
)
