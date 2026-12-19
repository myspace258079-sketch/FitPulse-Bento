package com.fitpulse.bento.data.catalog

import com.fitpulse.bento.data.format.JsonDocument
import com.fitpulse.bento.data.format.JsonValue
import com.fitpulse.bento.data.local.ExerciseSeed
import java.security.MessageDigest
import java.util.Locale

data class ExerciseCatalogPack(
    val version: String,
    val exercises: List<ExerciseSeed>
)

object CatalogPackCodec {
    private const val SCHEMA_VERSION = 1
    private val allowedDays = setOf("Mon", "Wed", "Thu", "Fri", "Sat")

    fun parse(source: String): ExerciseCatalogPack {
        require(source.isNotBlank()) { "Catalog payload is empty." }
        val envelope = JsonDocument.parse(source).asObject("catalog envelope")
        val schemaVersion = envelope.requiredNumber("schemaVersion").toIntExact()
        require(schemaVersion == SCHEMA_VERSION) { "Unsupported catalog schema version." }
        val payload = envelope.requiredString("payload")
        val expectedChecksum = envelope.requiredString("sha256").lowercase(Locale.ROOT)
        require(expectedChecksum.matches(Regex("[a-f0-9]{64}"))) { "Invalid catalog checksum." }
        val actualChecksum = sha256Hex(payload.toByteArray(Charsets.UTF_8))
        require(MessageDigest.isEqual(expectedChecksum.toByteArray(), actualChecksum.toByteArray())) {
            "Catalog checksum verification failed."
        }

        val document = JsonDocument.parse(payload).asObject("catalog data")
        val version = document.requiredString("catalogVersion")
        require(version.isNotBlank() && version.length <= 64) { "Invalid catalog version." }
        val entries = document.requiredArray("exercises")
        require(entries.isNotEmpty() && entries.size <= MAX_EXERCISES) { "Catalog exercise count is out of range." }
        val exercises = entries.map { item ->
            val exercise = item.asObject("exercise")
            val name = exercise.requiredString("name").validatedText("exercise name", 100)
            val muscle = exercise.requiredString("muscle").validatedText("muscle", 60)
            val equipment = exercise.requiredString("equipment").validatedText("equipment", 60)
            val days = exercise.requiredString("days").validatedText("days", 40)
            val dayTokens = days.split('·').map { it.trim() }
            require(dayTokens.isNotEmpty() && dayTokens.all { it in allowedDays }) { "Catalog contains an unsupported training day." }
            val previousKg = exercise.requiredNumber("previousKg")
            require(previousKg.isFinite() && previousKg in 0.0..1_000.0) { "Invalid previous exercise weight." }
            val previousReps = exercise.requiredNumber("previousReps").toIntExact()
            require(previousReps in 1..1_000) { "Invalid previous rep count." }
            val cardio = exercise.requiredBoolean("cardio")
            ExerciseSeed(name, muscle, equipment, dayTokens.joinToString(" · "), previousKg, previousReps, cardio)
        }
        require(exercises.map { it.name.lowercase(Locale.ROOT) }.distinct().size == exercises.size) {
            "Catalog exercise names must be unique."
        }
        return ExerciseCatalogPack(version, exercises)
    }

    fun sha256Hex(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes)
        .joinToString("") { byte -> "%02x".format(byte) }

    private fun String.validatedText(field: String, maxLength: Int): String {
        require(isNotBlank() && length <= maxLength && none { it.isISOControl() }) { "Invalid $field." }
        return this
    }

    private fun JsonValue.asObject(field: String): Map<String, JsonValue> =
        (this as? JsonValue.ObjectValue)?.values ?: invalid("$field object")

    private fun Map<String, JsonValue>.requiredArray(key: String): List<JsonValue> =
        (this[key] as? JsonValue.ArrayValue)?.values ?: invalid("$key array")

    private fun Map<String, JsonValue>.requiredString(key: String): String =
        (this[key] as? JsonValue.StringValue)?.value ?: invalid("$key string")

    private fun Map<String, JsonValue>.requiredNumber(key: String): Double =
        (this[key] as? JsonValue.NumberValue)?.value?.toDoubleOrNull() ?: invalid("$key number")

    private fun Map<String, JsonValue>.requiredBoolean(key: String): Boolean =
        (this[key] as? JsonValue.BooleanValue)?.value ?: invalid("$key boolean")

    private fun Double.toIntExact(): Int =
        toInt().also { require(isFinite() && it.toDouble() == this) { "Expected integer." } }

    private fun invalid(field: String): Nothing = throw IllegalArgumentException("Invalid $field.")

    private const val MAX_EXERCISES = 500
}
