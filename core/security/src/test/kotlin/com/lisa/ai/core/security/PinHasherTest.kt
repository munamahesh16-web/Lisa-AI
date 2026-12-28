package com.lisa.ai.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun hashesAndVerifiesPinWithSalt() {
        val h1 = PinHasher.hashPin("2468")
        val h2 = PinHasher.hashPin("2468")
        assertNotEquals("Salted hashes must differ", h1, h2)
        assertTrue(PinHasher.verifyPin("2468", h1))
        assertTrue(PinHasher.verifyPin("2468", h2))
        assertFalse(PinHasher.verifyPin("1357", h1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsShortPin() {
        PinHasher.hashPin("12")
    }

    @Test
    fun masksApiKeysProperly() {
        assertEquals("Not configured", PinHasher.maskApiKey(""))
        assertEquals("AIza••••••••7890", PinHasher.maskApiKey("AIzaSyFakeKeyForTesting1234567890"))
    }
}
