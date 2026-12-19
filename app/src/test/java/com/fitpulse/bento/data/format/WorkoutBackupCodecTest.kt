package com.fitpulse.bento.data.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WorkoutBackupCodecTest {
    private val sample = WorkoutBackup(
        workouts = listOf(
            BackupWorkout(
                id = 7,
                title = "शुक्रवार \"strength\"",
                startedAt = 1_700_000_000_000,
                finishedAt = 1_700_000_120_000,
                notes = "Strong set,\nkeep form",
                exercises = listOf(
                    BackupExercise(
                        name = "Cable \"row\", wide\nbar",
                        sets = listOf(BackupSet(1, 42.5, 10, "Drop, controlled"))
                    )
                )
            )
        ),
        dailyActivity = listOf(BackupActivity("2026-12-19", 4_000, 180.5, 750, "Health Connect")),
        bodyMetrics = listOf(BackupBodyMetric(1_700_000_000_000, 68.5, 170.0))
    )

    @Test
    fun jsonExportRoundTripsQuotedAndUnicodeTextAndCounts() {
        val encoded = WorkoutBackupCodec.toJson(sample)
        val decoded = WorkoutBackupCodec.parseJson(encoded)

        assertEquals(sample, decoded)
        assertEquals(BackupVerification(1, 1, 1, 1), WorkoutBackupCodec.verifyJson(encoded))
    }

    @Test
    fun readsPreviouslyExportedJsonWithoutSchemaVersion() {
        val previousExport = """
            {"workouts":[{"id":2,"title":"Mon training","startedAt":10,"finishedAt":null,"notes":"",
            "exercises":[{"name":"Bench press","sets":[]}]}],"dailyActivity":[],"bodyMetrics":[]}
        """.trimIndent()

        assertEquals(1, WorkoutBackupCodec.verifyJson(previousExport).workoutCount)
    }

    @Test
    fun csvExportEscapesCommaQuotesAndNewlinesAndRoundTripsSets() {
        val encoded = WorkoutBackupCodec.toCsv(sample)
        val decoded = WorkoutBackupCodec.parseCsv(encoded)

        assertEquals(
            listOf(BackupCsvSet(7, 1_700_000_000_000, "Cable \"row\", wide\nbar", 1, 42.5, 10, "Drop, controlled")),
            decoded
        )
        assertEquals(BackupVerification(1, 1, 0, 0), WorkoutBackupCodec.verifyCsv(encoded))
    }

    @Test
    fun rejectsEmptyAndCorruptBackupDocuments() {
        assertThrows(IllegalArgumentException::class.java) { WorkoutBackupCodec.parseJson("") }
        assertThrows(IllegalArgumentException::class.java) { WorkoutBackupCodec.parseJson("{\"workouts\":[}") }
        assertThrows(IllegalArgumentException::class.java) { WorkoutBackupCodec.parseCsv("") }
        assertThrows(IllegalArgumentException::class.java) {
            WorkoutBackupCodec.parseCsv("workout_id,started_at,exercise,set,weight_kg,reps,tag\n1,2,\"broken,1,2,3,4,Normal")
        }
    }
}
