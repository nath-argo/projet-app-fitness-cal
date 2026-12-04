package com.nathargo.caloriefit.data.profile

import com.nathargo.caloriefit.data.security.SecureStore
import com.nathargo.caloriefit.domain.Sex
import com.nathargo.caloriefit.domain.UserProfile
import org.json.JSONObject

/**
 * Profil stocké localement et chiffré (Keystore). Aucune donnée ne sort de l'appareil en V1.
 */
class ProfileStore(private val secureStore: SecureStore) {

    fun load(): UserProfile? =
        secureStore.load()?.let { bytes ->
            runCatching { fromJson(String(bytes, Charsets.UTF_8)) }.getOrNull()
        }

    fun save(profile: UserProfile) {
        secureStore.save(toJson(profile).toByteArray(Charsets.UTF_8))
    }

    private fun toJson(profile: UserProfile): String =
        JSONObject().apply {
            put(KEY_SEX, profile.sex.name)
            put(KEY_AGE, profile.ageYears)
            put(KEY_HEIGHT, profile.heightCm)
            put(KEY_WEIGHT, profile.weightKg)
            put(KEY_BODY_FAT, profile.bodyFatPercent ?: JSONObject.NULL)
        }.toString()

    private fun fromJson(text: String): UserProfile {
        val json = JSONObject(text)
        return UserProfile(
            sex = Sex.valueOf(json.optString(KEY_SEX, Sex.MALE.name)),
            ageYears = json.optInt(KEY_AGE, 40),
            heightCm = json.optDouble(KEY_HEIGHT, 175.0),
            weightKg = json.optDouble(KEY_WEIGHT, 75.0),
            bodyFatPercent = if (json.isNull(KEY_BODY_FAT)) null else json.optDouble(KEY_BODY_FAT),
        )
    }

    companion object {
        private const val KEY_SEX = "sex"
        private const val KEY_AGE = "ageYears"
        private const val KEY_HEIGHT = "heightCm"
        private const val KEY_WEIGHT = "weightKg"
        private const val KEY_BODY_FAT = "bodyFatPercent"
    }
}
