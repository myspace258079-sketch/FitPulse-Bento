package com.fitpulse.bento.data.format

data class BackupSet(
    val number: Int,
    val weightKg: Double,
    val reps: Int,
    val tag: String
)

data class BackupExercise(
    val name: String,
    val sets: List<BackupSet>
)

data class BackupWorkout(
    val id: Long,
    val title: String,
    val startedAt: Long,
    val finishedAt: Long?,
    val notes: String,
    val exercises: List<BackupExercise>
)

data class BackupActivity(
    val day: String,
    val steps: Long,
    val activeCalories: Double,
    val waterMl: Int,
    val source: String
)

data class BackupBodyMetric(
    val recordedAt: Long,
    val weightKg: Double,
    val heightCm: Double
)

data class WorkoutBackup(
    val workouts: List<BackupWorkout>,
    val dailyActivity: List<BackupActivity>,
    val bodyMetrics: List<BackupBodyMetric>
) {
    val setCount: Int
        get() = workouts.sumOf { workout -> workout.exercises.sumOf { it.sets.size } }
}

data class BackupCsvSet(
    val workoutId: Long,
    val startedAt: Long,
    val exercise: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val tag: String
)

data class BackupVerification(
    val workoutCount: Int,
    val setCount: Int,
    val activityDays: Int,
    val bodyMetrics: Int
)

object WorkoutBackupCodec {
    private const val SCHEMA_VERSION = 1
    private val csvHeader = listOf("workout_id", "started_at", "exercise", "set", "weight_kg", "reps", "tag")

    fun toJson(backup: WorkoutBackup): String = buildString {
        append("{\"schemaVersion\":$SCHEMA_VERSION,\"workouts\":[")
        backup.workouts.forEachIndexed { index, workout ->
            if (index > 0) append(',')
            append("{\"id\":${workout.id},\"title\":${JsonDocument.quote(workout.title)},")
            append("\"startedAt\":${workout.startedAt},\"finishedAt\":${workout.finishedAt ?: "null"},")
            append("\"notes\":${JsonDocument.quote(workout.notes)},\"exercises\":[")
            workout.exercises.forEachIndexed { exerciseIndex, exercise ->
                if (exerciseIndex > 0) append(',')
                append("{\"name\":${JsonDocument.quote(exercise.name)},\"sets\":[")
                exercise.sets.forEachIndexed { setIndex, set ->
                    if (setIndex > 0) append(',')
                    append("{\"number\":${set.number},\"weightKg\":${set.weightKg},")
                    append("\"reps\":${set.reps},\"tag\":${JsonDocument.quote(set.tag)}}")
                }
                append("]}")
            }
            append("]}")
        }
        append("],\"dailyActivity\":[")
        backup.dailyActivity.forEachIndexed { index, activity ->
            if (index > 0) append(',')
            append("{\"day\":${JsonDocument.quote(activity.day)},\"steps\":${activity.steps},")
            append("\"activeCalories\":${activity.activeCalories},\"waterMl\":${activity.waterMl},")
            append("\"source\":${JsonDocument.quote(activity.source)}}")
        }
        append("],\"bodyMetrics\":[")
        backup.bodyMetrics.forEachIndexed { index, metric ->
            if (index > 0) append(',')
            append("{\"recordedAt\":${metric.recordedAt},\"weightKg\":${metric.weightKg},")
            append("\"heightCm\":${metric.heightCm}}")
        }
        append("]}")
    }

    fun toCsv(backup: WorkoutBackup): String = buildString {
        appendLine(csvHeader.joinToString(","))
        backup.workouts.forEach { workout ->
            workout.exercises.forEach { exercise ->
                exercise.sets.forEach { set ->
                    appendLine(
                        listOf(
                            workout.id.toString(),
                            workout.startedAt.toString(),
                            exercise.name,
                            set.number.toString(),
                            set.weightKg.toString(),
                            set.reps.toString(),
                            set.tag
                        ).joinToString(",") { csvField(it) }
                    )
                }
            }
        }
    }

    fun parseJson(source: String): WorkoutBackup {
        val root = JsonDocument.parse(source).asObject("backup")
        val schemaVersion = root["schemaVersion"]?.asInt("schemaVersion") ?: 1
        require(schemaVersion == SCHEMA_VERSION) { "Unsupported backup schema version." }
        val workouts = root.requiredArray("workouts").map { item ->
            val value = item.asObject("workout")
            val startedAt = value.requiredLong("startedAt")
            BackupWorkout(
                id = value.requiredLong("id").also { require(it > 0) { "Invalid workout id." } },
                title = value.requiredString("title").requireNonBlank("workout title"),
                startedAt = startedAt.also { require(it >= 0) { "Invalid workout start time." } },
                finishedAt = value["finishedAt"].nullableLong("finishedAt"),
                notes = value.requiredString("notes"),
                exercises = value.requiredArray("exercises").map { exerciseItem ->
                    val exercise = exerciseItem.asObject("exercise")
                    BackupExercise(
                        name = exercise.requiredString("name").requireNonBlank("exercise name"),
                        sets = exercise.requiredArray("sets").map { setItem ->
                            val set = setItem.asObject("set")
                            BackupSet(
                                number = set.requiredInt("number").also { require(it > 0) { "Invalid set number." } },
                                weightKg = set.requiredDouble("weightKg").also {
                                    require(it.isFinite() && it >= 0.0) { "Invalid set weight." }
                                },
                                reps = set.requiredInt("reps").also { require(it > 0) { "Invalid rep count." } },
                                tag = set.requiredString("tag").requireNonBlank("set tag")
                            )
                        }
                    )
                }
            )
        }
        val activity = root["dailyActivity"]?.asArray("dailyActivity").orEmpty().map { item ->
            val value = item.asObject("daily activity")
            BackupActivity(
                day = value.requiredString("day").requireNonBlank("activity day"),
                steps = value.requiredLong("steps").also { require(it >= 0) { "Invalid step count." } },
                activeCalories = value.requiredDouble("activeCalories").also {
                    require(it.isFinite() && it >= 0.0) { "Invalid active calories." }
                },
                waterMl = value.requiredInt("waterMl").also { require(it >= 0) { "Invalid water amount." } },
                source = value.requiredString("source")
            )
        }
        val metrics = root["bodyMetrics"]?.asArray("bodyMetrics").orEmpty().map { item ->
            val value = item.asObject("body metric")
            BackupBodyMetric(
                recordedAt = value.requiredLong("recordedAt").also { require(it >= 0) { "Invalid metric timestamp." } },
                weightKg = value.requiredDouble("weightKg").also {
                    require(it.isFinite() && it > 0.0) { "Invalid metric weight." }
                },
                heightCm = value.requiredDouble("heightCm").also {
                    require(it.isFinite() && it > 0.0) { "Invalid metric height." }
                }
            )
        }
        return WorkoutBackup(workouts, activity, metrics)
    }

    fun parseCsv(source: String): List<BackupCsvSet> {
        val rows = parseCsvRows(source)
        require(rows.isNotEmpty() && rows.first() == csvHeader) { "CSV header does not match FitPulse export format." }
        return rows.drop(1).filterNot { row -> row.size == 1 && row.single().isEmpty() }.map { row ->
            require(row.size == csvHeader.size) { "CSV row has the wrong number of columns." }
            BackupCsvSet(
                workoutId = row[0].toLongOrNull()?.also { require(it > 0) } ?: invalid("workout id"),
                startedAt = row[1].toLongOrNull()?.also { require(it >= 0) } ?: invalid("start time"),
                exercise = row[2].requireNonBlank("exercise name"),
                setNumber = row[3].toIntOrNull()?.also { require(it > 0) } ?: invalid("set number"),
                weightKg = row[4].toDoubleOrNull()?.also { require(it.isFinite() && it >= 0.0) } ?: invalid("weight"),
                reps = row[5].toIntOrNull()?.also { require(it > 0) } ?: invalid("rep count"),
                tag = row[6].requireNonBlank("set tag")
            )
        }
    }

    fun verifyJson(source: String): BackupVerification = parseJson(source).let {
        BackupVerification(it.workouts.size, it.setCount, it.dailyActivity.size, it.bodyMetrics.size)
    }

    fun verifyCsv(source: String): BackupVerification = parseCsv(source).let {
        BackupVerification(it.map(BackupCsvSet::workoutId).distinct().size, it.size, 0, 0)
    }

    private fun csvField(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }

    private fun parseCsvRows(source: String): List<List<String>> {
        require(source.isNotBlank()) { "CSV document is empty." }
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var afterQuote = false
        var index = 0
        while (index < source.length) {
            val character = source[index]
            if (quoted) {
                when {
                    character == '"' && source.getOrNull(index + 1) == '"' -> {
                        field.append('"')
                        index++
                    }
                    character == '"' -> {
                        quoted = false
                        afterQuote = true
                    }
                    else -> field.append(character)
                }
            } else {
                when {
                    afterQuote && character == ',' -> {
                        row += field.toString()
                        field.setLength(0)
                        afterQuote = false
                    }
                    afterQuote && character in "\r\n" -> {
                        row += field.toString()
                        field.setLength(0)
                        rows += row
                        row = mutableListOf()
                        afterQuote = false
                        if (character == '\r' && source.getOrNull(index + 1) == '\n') index++
                    }
                    afterQuote -> invalid("unexpected character after quoted CSV field")
                    character == '"' && field.isEmpty() -> quoted = true
                    character == ',' -> {
                        row += field.toString()
                        field.setLength(0)
                    }
                    character in "\r\n" -> {
                        row += field.toString()
                        field.setLength(0)
                        rows += row
                        row = mutableListOf()
                        if (character == '\r' && source.getOrNull(index + 1) == '\n') index++
                    }
                    character == '"' -> invalid("quote inside unquoted CSV field")
                    else -> field.append(character)
                }
            }
            index++
        }
        require(!quoted) { "Unterminated quoted CSV field." }
        if (field.isNotEmpty() || row.isNotEmpty() || afterQuote) {
            row += field.toString()
            rows += row
        }
        return rows
    }

    private fun invalid(field: String): Nothing = throw IllegalArgumentException("Invalid $field.")

    private fun String.requireNonBlank(field: String): String = also { require(isNotBlank()) { "Invalid $field." } }

    private fun JsonValue.asObject(field: String): Map<String, JsonValue> =
        (this as? JsonValue.ObjectValue)?.values ?: invalid("$field object")

    private fun JsonValue.asArray(field: String): List<JsonValue> =
        (this as? JsonValue.ArrayValue)?.values ?: invalid("$field array")

    private fun JsonValue.asInt(field: String): Int =
        (this as? JsonValue.NumberValue)?.value?.toLongOrNull()?.let { value ->
            value.toInt().also { require(it.toLong() == value) { "Invalid $field integer." } }
        } ?: invalid("$field integer")

    private fun Map<String, JsonValue>.requiredArray(key: String): List<JsonValue> =
        (this[key] ?: invalid("missing $key")).asArray(key)

    private fun Map<String, JsonValue>.requiredString(key: String): String =
        (this[key] as? JsonValue.StringValue)?.value ?: invalid("$key string")

    private fun Map<String, JsonValue>.requiredLong(key: String): Long =
        (this[key] as? JsonValue.NumberValue)?.value?.toLongOrNull() ?: invalid("$key integer")

    private fun Map<String, JsonValue>.requiredInt(key: String): Int =
        requiredLong(key).toInt().also { require(it.toLong() == requiredLong(key)) { "Invalid $key integer." } }

    private fun Map<String, JsonValue>.requiredDouble(key: String): Double =
        (this[key] as? JsonValue.NumberValue)?.value?.toDoubleOrNull() ?: invalid("$key number")

    private fun Map<String, JsonValue>.nullableLong(key: String): Long? = when (val value = this[key]) {
        null, JsonValue.NullValue -> null
        is JsonValue.NumberValue -> value.value.toLongOrNull() ?: invalid("$key integer")
        else -> invalid("$key integer or null")
    }
}
