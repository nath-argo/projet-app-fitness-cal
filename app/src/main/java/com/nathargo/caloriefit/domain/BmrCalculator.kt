package com.nathargo.caloriefit.domain

object BmrCalculator {

    fun leanMassKg(weightKg: Double, bodyFatPercent: Double): Double =
        weightKg * (1.0 - bodyFatPercent / 100.0)

    fun katchMcArdle(weightKg: Double, bodyFatPercent: Double): Double =
        370.0 + 21.6 * leanMassKg(weightKg, bodyFatPercent)

    fun mifflinStJeor(sex: Sex, ageYears: Int, heightCm: Double, weightKg: Double): Double {
        val base = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears
        return if (sex == Sex.MALE) base + 5.0 else base - 161.0
    }

    const val KATCH_METHOD = "Katch-McArdle"
    const val MIFFLIN_METHOD = "Mifflin-St Jeor"

    fun bmr(profile: UserProfile): Double {
        val bodyFat = profile.bodyFatPercent
        if (bodyFat != null && bodyFat in MIN_BODY_FAT..MAX_BODY_FAT) {
            return katchMcArdle(profile.weightKg, bodyFat)
        }
        return mifflinStJeor(profile.sex, profile.ageYears, profile.heightCm, profile.weightKg)
    }

    fun methodFor(profile: UserProfile): String {
        val bodyFat = profile.bodyFatPercent
        return if (bodyFat != null && bodyFat in MIN_BODY_FAT..MAX_BODY_FAT) KATCH_METHOD else MIFFLIN_METHOD
    }

    private const val MIN_BODY_FAT = 3.0
    private const val MAX_BODY_FAT = 60.0
}
