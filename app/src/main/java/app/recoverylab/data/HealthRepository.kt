package app.recoverylab.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import app.recoverylab.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlin.reflect.KClass

/** Reads everything from Health Connect: watch data via Gadgetbridge, workouts via Hevy. */
class HealthRepository(private val context: Context) {

    companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"

        private val TYPES = listOf<KClass<out Record>>(
            HeartRateRecord::class,
            HeartRateVariabilityRmssdRecord::class,
            OxygenSaturationRecord::class,
            SleepSessionRecord::class,
            StepsRecord::class,
            ActiveCaloriesBurnedRecord::class,
            TotalCaloriesBurnedRecord::class,
            ExerciseSessionRecord::class
        )

        val PERMISSIONS: Set<String> = TYPES.map { HealthPermission.getReadPermission(it) }.toSet()

        fun sdkStatus(context: Context): Int = HealthConnectClient.getSdkStatus(context)
    }

    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun grantedPermissions(): Set<String> =
        client.permissionController.getGrantedPermissions()

    /** Reads every page of a record type. Returns empty if the permission is missing. */
    private suspend inline fun <reified T : Record> fetch(
        granted: Set<String>,
        from: Instant,
        to: Instant
    ): List<T> {
        if (HealthPermission.getReadPermission(T::class) !in granted) return emptyList()
        val out = ArrayList<T>()
        var token: String? = null
        try {
            do {
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = T::class,
                        timeRangeFilter = TimeRangeFilter.between(from, to),
                        pageSize = 5000,
                        pageToken = token
                    )
                )
                out.addAll(response.records)
                token = response.pageToken
            } while (!token.isNullOrEmpty())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Keep whatever pages were read; the Data check screen will show the gap.
        }
        return out
    }

    suspend fun load(): RawData {
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val from = LocalDate.now(zone).minusDays(Config.FETCH_DAYS.toLong())
            .atStartOfDay(zone).toInstant()
        val weekAgo = now.minus(7, ChronoUnit.DAYS)
        val granted = grantedPermissions()

        val hrRecs = fetch<HeartRateRecord>(granted, from, now)
        val hrvRecs = fetch<HeartRateVariabilityRmssdRecord>(granted, from, now)
        val spo2Recs = fetch<OxygenSaturationRecord>(granted, from, now)
        val sleepRecs = fetch<SleepSessionRecord>(granted, from, now)
        val stepRecs = fetch<StepsRecord>(granted, from, now)
        val activeRecs = fetch<ActiveCaloriesBurnedRecord>(granted, from, now)
        val totalRecs = fetch<TotalCaloriesBurnedRecord>(granted, from, now)
        val exerciseRecs = fetch<ExerciseSessionRecord>(granted, from, now)

        fun info(
            label: String,
            type: KClass<out Record>,
            recs: List<Record>,
            recent: Int
        ) = SourceInfo(
            label = label,
            granted = HealthPermission.getReadPermission(type) in granted,
            recentCount = recent,
            origins = recs.map { it.metadata.dataOrigin.packageName }.toSet()
        )

        val sources = listOf(
            info("Heart rate", HeartRateRecord::class, hrRecs, hrRecs.count { it.endTime >= weekAgo }),
            info("Heart rate variability", HeartRateVariabilityRmssdRecord::class, hrvRecs, hrvRecs.count { it.time >= weekAgo }),
            info("Blood oxygen", OxygenSaturationRecord::class, spo2Recs, spo2Recs.count { it.time >= weekAgo }),
            info("Sleep", SleepSessionRecord::class, sleepRecs, sleepRecs.count { it.endTime >= weekAgo }),
            info("Steps", StepsRecord::class, stepRecs, stepRecs.count { it.endTime >= weekAgo }),
            info("Active calories", ActiveCaloriesBurnedRecord::class, activeRecs, activeRecs.count { it.endTime >= weekAgo }),
            info("Total calories", TotalCaloriesBurnedRecord::class, totalRecs, totalRecs.count { it.endTime >= weekAgo }),
            info("Workouts", ExerciseSessionRecord::class, exerciseRecs, exerciseRecs.count { it.endTime >= weekAgo })
        )

        return RawData(
            loadedAt = now,
            heartRate = hrRecs
                .flatMap { r -> r.samples.map { Sample(it.time, it.beatsPerMinute.toDouble()) } }
                .sortedBy { it.time },
            hrv = hrvRecs
                .map { Sample(it.time, it.heartRateVariabilityMillis) }
                .sortedBy { it.time },
            spo2 = spo2Recs
                .map { Sample(it.time, it.percentage.value) }
                .sortedBy { it.time },
            sleep = sleepRecs.map { r ->
                SleepSession(
                    start = r.startTime,
                    end = r.endTime,
                    segments = r.stages.map { StageSegment(it.startTime, it.endTime, mapStage(it.stage)) }
                )
            }.sortedBy { it.start },
            steps = stepRecs.map { Bucket(it.startTime, it.endTime, it.count.toDouble()) }.sortedBy { it.start },
            activeKcal = activeRecs.map { Bucket(it.startTime, it.endTime, it.energy.inKilocalories) },
            totalKcal = totalRecs.map { Bucket(it.startTime, it.endTime, it.energy.inKilocalories) },
            workouts = exerciseRecs.map { r ->
                val type = exerciseName(r.exerciseType)
                Workout(
                    title = r.title?.takeIf { it.isNotBlank() } ?: type,
                    type = type,
                    start = r.startTime,
                    end = r.endTime,
                    origin = r.metadata.dataOrigin.packageName
                )
            }.sortedBy { it.start },
            sources = sources
        )
    }

    private fun mapStage(stage: Int): SleepStage = when (stage) {
        SleepSessionRecord.STAGE_TYPE_AWAKE,
        SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED,
        SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> SleepStage.AWAKE
        SleepSessionRecord.STAGE_TYPE_DEEP -> SleepStage.DEEP
        SleepSessionRecord.STAGE_TYPE_REM -> SleepStage.REM
        else -> SleepStage.LIGHT // light, generic "sleeping", unknown
    }

    private fun exerciseName(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Strength training"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL -> "Swimming"
        else -> "Workout"
    }
}
