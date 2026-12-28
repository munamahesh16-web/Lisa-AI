package com.lisa.ai.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    @Test
    fun evaluatesArithmeticAndPrecedence() {
        val res = CalculatorEngine.evaluate("(12 + 8) * 3 / 4 ^ 1").getOrThrow()
        assertEquals(15.0, res, 1e-9)
        assertEquals("15", CalculatorEngine.formatResult(res))
    }

    @Test
    fun evaluatesScientificFunctions() {
        val res = CalculatorEngine.evaluate("sqrt(144) + sin(90) + abs(-5)").getOrThrow()
        assertEquals(18.0, res, 1e-9)
    }

    @Test
    fun rejectsDivisionByZeroAndBadInput() {
        assertTrue(CalculatorEngine.evaluate("10 / 0").isFailure)
        assertTrue(CalculatorEngine.evaluate("sqrt(16").isFailure)
        assertTrue(CalculatorEngine.evaluate("exec(1)").isFailure)
        assertTrue(CalculatorEngine.evaluate("   ").isFailure)
    }
}
