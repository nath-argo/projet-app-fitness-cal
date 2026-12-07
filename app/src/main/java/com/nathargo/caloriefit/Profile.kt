package com.nathargo.caloriefit

import android.content.Context
import java.time.LocalDate

data class UserProfile(
    val sex: String = "", // "H" ou "F"
    val birthYear: Int = 0,
    val heightCm: Float = 0f,
    val weightKg: Float = 0f,
    val bodyFatPercent: Float = 0f, // 0 = non renseigné
) {
    val age: Int?
        get() = if (birthYear in 1900..LocalDate.now().year) LocalDate.now().year - birthYear else null
}

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)

    fun load(): UserProfile = UserProfile(
        sex = prefs.getString("sex", "") ?: "",
        birthYear = prefs.getInt("birthYear", 0),
        heightCm = prefs.getFloat("heightCm", 0f),
        weightKg = prefs.getFloat("weightKg", 0f),
        bodyFatPercent = prefs.getFloat("bodyFat", 0f),
    )

    fun save(profile: UserProfile) {
        prefs.edit()
            .putString("sex", profile.sex)
            .putInt("birthYear", profile.birthYear)
            .putFloat("heightCm", profile.heightCm)
            .putFloat("weightKg", profile.weightKg)
            .putFloat("bodyFat", profile.bodyFatPercent)
            .apply()
    }
}

/**
 * Métabolisme de base (kcal/jour).
 * Katch-McArdle si % de masse grasse connu (3–60 %), sinon Mifflin-St Jeor.
 */
object Bmr {
    fun kcalPerDay(profile: UserProfile): Pair<Double, String>? {
        if (profile.weightKg <= 0f) return null
        if (profile.bodyFatPercent in 3f..60f) {
            val leanMass = profile.weightKg * (1 - profile.bodyFatPercent / 100f)
            return 370.0 + 21.6 * leanMass to "Katch-McArdle"
        }
        val age = profile.age ?: return null
        val base = 10.0 * profile.weightKg + 6.25 * profile.heightCm - 5.0 * age
        return if (profile.sex == "F") base - 161.0 to "Mifflin-St Jeor"
        else base + 5.0 to "Mifflin-St Jeor"
    }
}
