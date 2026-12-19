package com.fitpulse.bento.data.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CatalogPackCodecTest {
    @Test
    fun parsesVersionedChecksumProtectedCatalog() {
        val payload = """{"catalogVersion":"2026.1","exercises":[{"name":"Cable Row","muscle":"Back","equipment":"Cable","days":"Mon · Thu","previousKg":32.5,"previousReps":10,"cardio":false}]}"""
        val catalog = CatalogPackCodec.parse(envelope(payload))

        assertEquals("2026.1", catalog.version)
        assertEquals("Cable Row", catalog.exercises.single().name)
        assertEquals("Mon · Thu", catalog.exercises.single().days)
    }

    @Test
    fun rejectsInvalidChecksumSchemaAndEmptyInput() {
        val payload = """{"catalogVersion":"2026.1","exercises":[]}"""
        assertThrows(IllegalArgumentException::class.java) { CatalogPackCodec.parse("") }
        assertThrows(IllegalArgumentException::class.java) {
            CatalogPackCodec.parse(envelope(payload).replace("\"sha256\":\"", "\"sha256\":\"0"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            CatalogPackCodec.parse("""{"schemaVersion":2,"payload":"{}","sha256":"${"0".repeat(64)}"}""")
        }
    }

    @Test
    fun rejectsCorruptExerciseFieldsAndUnsupportedDays() {
        val payload = """{"catalogVersion":"2026.1","exercises":[{"name":"Run","muscle":"Cardio","equipment":"Treadmill","days":"Sun","previousKg":0,"previousReps":10,"cardio":true}]}"""
        assertThrows(IllegalArgumentException::class.java) { CatalogPackCodec.parse(envelope(payload)) }
    }

    private fun envelope(payload: String): String =
        """{"schemaVersion":1,"payload":${quote(payload)},"sha256":"${CatalogPackCodec.sha256Hex(payload.toByteArray())}"}"""

    private fun quote(value: String): String = buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                else -> append(char)
            }
        }
        append('"')
    }
}
