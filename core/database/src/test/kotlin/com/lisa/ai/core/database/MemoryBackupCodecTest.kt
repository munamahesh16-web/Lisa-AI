package com.lisa.ai.core.database

import com.lisa.ai.core.common.MemoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryBackupCodecTest {

    @Test
    fun roundTripsMemoriesJson() {
        val input = listOf(
            MemoryItem(key = "Nickname", value = "Jaan", category = "Preference", updatedAt = 1000L),
            MemoryItem(key = "Project", value = "Lisa AI Android app", category = "Ongoing", updatedAt = 2000L)
        )
        val json = MemoryBackupCodec.encode(input)
        val decoded = MemoryBackupCodec.decode(json).getOrThrow()
        assertEquals(2, decoded.size)
        assertEquals("Nickname", decoded[0].key)
        assertEquals("Lisa AI Android app", decoded[1].value)
    }

    @Test
    fun failsGracefullyOnInvalidJson() {
        assertTrue(MemoryBackupCodec.decode("{invalid").isFailure)
    }
}
