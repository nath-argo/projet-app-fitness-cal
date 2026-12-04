package com.nathargo.caloriefit.domain

import androidx.health.connect.client.records.ExerciseSessionRecord

object ActivityCalorieCalculator {

    const val DEFAULT_MET = 4.0

    private val metsByType = mapOf(
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING to 3.5,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING to 9.8,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL to 9.0,
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING to 6.0,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING to 7.5,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY to 6.8,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL to 5.8,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER to 5.8,
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING to 3.7,
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING to 3.5,
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING to 8.0,
        ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT to 4.0,
    )

    fun metFor(exerciseType: Int): Double = metsByType[exerciseType] ?: DEFAULT_MET

    fun netKcal(met: Double, weightKg: Double, durationHours: Double, bmrKcalPerDay: Double): Double =
        met * weightKg * durationHours - bmrKcalPerDay / 24.0 * durationHours

    fun sessionNetKcal(
        exerciseType: Int,
        weightKg: Double,
        durationHours: Double,
        bmrKcalPerDay: Double,
    ): Double = netKcal(metFor(exerciseType), weightKg, durationHours, bmrKcalPerDay)
}
