package com.nathargo.caloriefit.data.hc

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateRequest
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.reflect.KClass

class HealthConnectManager(private val context: Context) {

    val sdkStatus: Int get() = HealthConnectClient.getSdkStatus(context)

    val isAvailable: Boolean get() = sdkStatus == HealthConnectClient.SDK_AVAILABLE

    private val client: HealthConnectClient get() = HealthConnectClient.getOrCreate(context)

    val readPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(BodyFatRecord::class),
        HealthPermission.getReadPermission(LeanBodyMassRecord::class),
        HealthPermission.getReadPermission(BasalMetabolicRateRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
    )

    val writePermissions: Set<String> = setOf(
        HealthPermission.getWritePermission(WeightRecord::class),
        HealthPermission.getWritePermission(StepsRecord::class),
        HealthPermission.getWritePermission(DistanceRecord::class),
        HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class),
    )

    val allPermissions: Set<String> get() = readPermissions + writePermissions

    fun hasReadPermissions(granted: Set<String>): Boolean = granted.containsAll(readPermissions)

    suspend fun readOriginCartography(since: Instant): List<OriginReport> {
        val now = Instant.now()
        val builder = CartographyBuilder()
        scan(builder, WeightRecord::class, since, now, "weight", "Poids") {
            String.format(Locale.FRANCE, "%.1f kg", it.weight.inKilograms)
        }
        scan(builder, BodyFatRecord::class, since, now, "body_fat", "Masse grasse") {
            String.format(Locale.FRANCE, "%.1f %%", it.percentage.value)
        }
        scan(builder, LeanBodyMassRecord::class, since, now, "lean_mass", "Masse maigre") {
            String.format(Locale.FRANCE, "%.1f kg", it.mass.inKilograms)
        }
        scan(builder, BasalMetabolicRateRecord::class, since, now, "bmr", "Métabolisme de base") {
            String.format(Locale.FRANCE, "%.0f kcal/jour", it.energy.inKilocalories)
        }
        scan(builder, StepsRecord::class, since, now, "steps", "Pas") {
            "${it.count} pas"
        }
        scan(builder, DistanceRecord::class, since, now, "distance", "Distance") {
            String.format(Locale.FRANCE, "%.0f m", it.distance.inMeters)
        }
        scan(builder, ActiveCaloriesBurnedRecord::class, since, now, "active_cal", "Calories actives") {
            String.format(Locale.FRANCE, "%.0f kcal", it.energy.inKilocalories)
        }
        scan(builder, TotalCaloriesBurnedRecord::class, since, now, "total_cal", "Calories totales") {
            String.format(Locale.FRANCE, "%.0f kcal", it.energy.inKilocalories)
        }
        scan(builder, HeartRateRecord::class, since, now, "heart_rate", "Fréquence cardiaque") {
            "${it.samples.size} mesures"
        }
        scan(builder, ExerciseSessionRecord::class, since, now, "exercise", "Session d'exercice") {
            it.describeSession()
        }
        return builder.build()
    }

    suspend fun readStepsAggregate(since: Instant): Long? =
        client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(since, Instant.now()),
            )
        )[StepsRecord.COUNT_TOTAL]

    suspend fun insertStepsProbe(): Instant {
        val now = Instant.now()
        client.insertRecords(
            listOf(
                StepsRecord(
                    count = 1L,
                    startTime = now.minusSeconds(60),
                    endTime = now,
                    startZoneOffset = null,
                    endZoneOffset = null,
                )
            )
        )
        return now
    }

    private suspend fun <T : Record> scan(
        builder: CartographyBuilder,
        type: KClass<T>,
        since: Instant,
        now: Instant,
        typeKey: String,
        label: String,
        describe: (T) -> String,
    ) {
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = type,
                timeRangeFilter = TimeRangeFilter.between(since, now),
                pageSize = 1000,
            )
        )
        for (record in response.records) {
            builder.observe(
                origin = record.metadata.dataOrigin.packageName,
                typeKey = typeKey,
                label = label,
                lastModified = record.metadata.lastModifiedTime,
                sample = describe(record),
            )
        }
    }

    private fun ExerciseSessionRecord.describeSession(): String {
        val typeLabel = exerciseTypeLabel(exerciseType)
        val minutes = Duration.between(startTime, endTime).toMinutes()
        return if (title.isBlank()) {
            "$typeLabel — $minutes min"
        } else {
            "\"$title\" ($typeLabel) — $minutes min"
        }
    }

    private fun exerciseTypeLabel(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Marche"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Course"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Randonnée"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Vélo"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING -> "Natation"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Musculation"
        ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT -> "Autre entraînement"
        else -> "Type $type"
    }

    private class CartographyBuilder {
        private val origins = LinkedHashMap<String, OriginBuilder>()

        fun observe(origin: String, typeKey: String, label: String, lastModified: Instant, sample: String) {
            origins.getOrPut(origin) { OriginBuilder(origin) }.observe(typeKey, label, lastModified, sample)
        }

        fun build(): List<OriginReport> =
            origins.values.map { it.build() }.sortedByDescending { it.totalRecords }
    }

    private class OriginBuilder(val packageName: String) {
        private val types = LinkedHashMap<String, TypeBuilder>()

        fun observe(typeKey: String, label: String, lastModified: Instant, sample: String) {
            types.getOrPut(typeKey) { TypeBuilder(typeKey, label) }.observe(lastModified, sample)
        }

        fun build(): OriginReport =
            OriginReport(packageName, types.values.map { it.build() })
    }

    private class TypeBuilder(val typeKey: String, val label: String) {
        var count: Int = 0
        var lastSeen: Instant? = null
        val samples = mutableListOf<String>()

        fun observe(lastModified: Instant, sample: String) {
            count += 1
            if (lastSeen == null || lastModified.isAfter(lastSeen)) lastSeen = lastModified
            if (samples.size < 5) samples.add(sample)
        }

        fun build(): OriginTypeStat =
            OriginTypeStat(typeKey, label, count, lastSeen, samples.toList())
    }
}
