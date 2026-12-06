package com.nathargo.caloriefit.data.hc

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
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
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.reflect.KClass

data class DailyTotal(
    val date: LocalDate,
    /** Pas corrigés : fusion des chevauchements, source principale (la plus complète). */
    val steps: Long,
    val distanceMeters: Double,
    val activeKcal: Double,
    val totalKcal: Double,
    /** Détail par provenance après déduplication intra-source (diagnostic du sur-comptage). */
    val stepsByOrigin: Map<String, Long>,
    val mainStepOrigin: String?,
)

data class SessionDetail(
    val startTime: Instant,
    val endTime: Instant,
    val exerciseType: Int,
    val title: String?,
    val origin: String,
    val distanceMeters: Double,
    val steps: Long,
)

data class ActiveSegment(
    val startTime: Instant,
    val endTime: Instant,
    val kcal: Double,
)

data class WeightSample(val time: Instant, val kilograms: Double)

data class BodyFatSample(val time: Instant, val percent: Double)

data class LeanMassSample(val time: Instant, val kilograms: Double)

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

    fun hasReadPermissions(granted: Set<String>): Boolean = granted.containsAll(readPermissions)

    /** Permissions réellement accordées, relues directement depuis Health Connect. */
    suspend fun currentGrantedPermissions(): Set<String> =
        client.permissionController.getGrantedPermissions()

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
            String.format(Locale.FRANCE, "%.0f kcal/jour", it.basalMetabolicRate.inKilocaloriesPerDay)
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

    /**
     * Totaux quotidiens avec correction des pas (D7 partiel) :
     * 1. par provenance, fusion des enregistrements qui se chevauchent (on garde le plus grand) ;
     * 2. le total du jour = la provenance la plus complète (évite le cumul inter-sources).
     */
    suspend fun readDailyTotals(since: Instant): List<DailyTotal> {
        val now = Instant.now()
        val zone = ZoneId.systemDefault()

        val stepsByOriginDay = HashMap<String, HashMap<LocalDate, Long>>()
        readAll(StepsRecord::class, since, now)
            .groupBy { it.metadata.dataOrigin.packageName ?: "inconnu" }
            .forEach { (origin, records) ->
                val byDay = stepsByOriginDay.getOrPut(origin) { HashMap() }
                mergeOverlappingSteps(records).forEach { record ->
                    val day = record.startTime.atZone(zone).toLocalDate()
                    byDay[day] = (byDay[day] ?: 0L) + record.count
                }
            }

        val distanceByDay = HashMap<LocalDate, Double>()
        readAll(DistanceRecord::class, since, now).forEach { record ->
            val day = record.startTime.atZone(zone).toLocalDate()
            distanceByDay[day] = (distanceByDay[day] ?: 0.0) + record.distance.inMeters
        }

        val activeByDay = HashMap<LocalDate, Double>()
        readAll(ActiveCaloriesBurnedRecord::class, since, now).forEach { record ->
            val day = record.startTime.atZone(zone).toLocalDate()
            activeByDay[day] = (activeByDay[day] ?: 0.0) + record.energy.inKilocalories
        }

        val totalByDay = HashMap<LocalDate, Double>()
        readAll(TotalCaloriesBurnedRecord::class, since, now).forEach { record ->
            val day = record.startTime.atZone(zone).toLocalDate()
            totalByDay[day] = (totalByDay[day] ?: 0.0) + record.energy.inKilocalories
        }

        val correctedStepsByDay = HashMap<LocalDate, Long>()
        stepsByOriginDay.values.forEach { byDay ->
            byDay.forEach { (day, steps) ->
                correctedStepsByDay[day] = maxOf(correctedStepsByDay[day] ?: 0L, steps)
            }
        }
        val mainOriginByDay = HashMap<LocalDate, String>()
        stepsByOriginDay.forEach { (origin, byDay) ->
            byDay.forEach { (day, steps) ->
                val currentBest = mainOriginByDay[day]
                if (currentBest == null || steps > (stepsByOriginDay[currentBest]?.get(day) ?: 0L)) {
                    mainOriginByDay[day] = origin
                }
            }
        }

        val days = (
            correctedStepsByDay.keys + distanceByDay.keys + activeByDay.keys +
                totalByDay.keys
            )
            .distinct()
            .sortedDescending()
        return days.map { day ->
            DailyTotal(
                date = day,
                steps = correctedStepsByDay[day] ?: 0L,
                distanceMeters = distanceByDay[day] ?: 0.0,
                activeKcal = activeByDay[day] ?: 0.0,
                totalKcal = totalByDay[day] ?: 0.0,
                stepsByOrigin = stepsByOriginDay.mapValues { it.value[day] ?: 0L }
                    .filterValues { it > 0L },
                mainStepOrigin = mainOriginByDay[day],
            )
        }
    }

    /**
     * Fusion des enregistrements de pas qui se chevauchent dans le temps, au sein d'une même
     * provenance : quand deux intervalles se superposent, on garde celui qui compte le plus.
     */
    private fun mergeOverlappingSteps(records: List<StepsRecord>): List<StepsRecord> {
        val sorted = records.sortedBy { it.startTime }
        val result = mutableListOf<StepsRecord>()
        for (record in sorted) {
            val last = result.lastOrNull()
            if (last != null && record.startTime < last.endTime) {
                if (record.count > last.count) result[result.lastIndex] = record
            } else {
                result.add(record)
            }
        }
        return result
    }

    suspend fun readActiveCalorieSegments(since: Instant): List<ActiveSegment> =
        readAll(ActiveCaloriesBurnedRecord::class, since, Instant.now()).map { record ->
            ActiveSegment(record.startTime, record.endTime, record.energy.inKilocalories)
        }

    /** Sessions enrichies : pas et distance recoupés depuis les enregistrements couvrant la session. */
    suspend fun readSessionDetails(since: Instant): List<SessionDetail> {
        val now = Instant.now()
        val sessions = readAll(ExerciseSessionRecord::class, since, now)
        if (sessions.isEmpty()) return emptyList()
        val steps = readAll(StepsRecord::class, since, now)
        val distances = readAll(DistanceRecord::class, since, now)

        return sessions.sortedByDescending { it.startTime }.map { record ->
            val start = record.startTime
            val end = record.endTime
            val stepsInSession = steps
                .filter { !it.startTime.isBefore(start) && !it.endTime.isAfter(end) }
                .sumOf { it.count }
            val distanceInSession = distances
                .filter { !it.startTime.isBefore(start) && !it.endTime.isAfter(end) }
                .sumOf { it.distance.inMeters }
            SessionDetail(
                startTime = start,
                endTime = end,
                exerciseType = record.exerciseType,
                title = record.title,
                origin = record.metadata.dataOrigin.packageName ?: "inconnu",
                distanceMeters = distanceInSession,
                steps = stepsInSession,
            )
        }
    }

    suspend fun readWeightHistory(since: Instant): List<WeightSample> =
        readAll(WeightRecord::class, since, Instant.now())
            .sortedByDescending { it.time }
            .map { WeightSample(it.time, it.weight.inKilograms) }

    suspend fun readBodyFatHistory(since: Instant): List<BodyFatSample> =
        readAll(BodyFatRecord::class, since, Instant.now())
            .sortedByDescending { it.time }
            .map { BodyFatSample(it.time, it.percentage.value) }

    suspend fun readLeanMassHistory(since: Instant): List<LeanMassSample> =
        readAll(LeanBodyMassRecord::class, since, Instant.now())
            .sortedByDescending { it.time }
            .map { LeanMassSample(it.time, it.mass.inKilograms) }

    suspend fun readLatestWeight(since: Instant): Double? =
        readAll(WeightRecord::class, since, Instant.now())
            .maxByOrNull { it.time }
            ?.weight
            ?.inKilograms

    suspend fun readLatestBmr(since: Instant): Double? =
        readAll(BasalMetabolicRateRecord::class, since, Instant.now())
            .maxByOrNull { it.time }
            ?.basalMetabolicRate
            ?.inKilocaloriesPerDay

    /** Lecture paginée avec plafond (anti-spinner). */
    private suspend fun <T : Record> readAll(
        type: KClass<T>,
        since: Instant,
        now: Instant,
        maxRecords: Int = MAX_RECORDS,
    ): List<T> {
        val records = mutableListOf<T>()
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = type,
                    timeRangeFilter = TimeRangeFilter.between(since, now),
                    pageSize = 1000,
                    pageToken = pageToken,
                )
            )
            records.addAll(response.records)
            pageToken = if (records.size >= maxRecords) null else response.pageToken
        } while (pageToken != null)
        return records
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
        readAll(type, since, now, maxRecords = CARTOGRAPHY_PAGE).forEach { record ->
            builder.observe(
                origin = record.metadata.dataOrigin.packageName ?: "inconnu",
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
        val name = title.orEmpty()
        return if (name.isBlank()) {
            "$typeLabel — $minutes min"
        } else {
            "\"$name\" ($typeLabel) — $minutes min"
        }
    }

    fun exerciseTypeLabel(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Marche"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Course"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "Tapis de course"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Randonnée"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Vélo"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "Vélo d'intérieur"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL -> "Natation (bassin)"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Natation (eau libre)"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Musculation"
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Haltérophilie"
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

    companion object {
        private const val MAX_RECORDS = 3000
        private const val CARTOGRAPHY_PAGE = 200
    }
}
