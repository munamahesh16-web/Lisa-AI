package com.lisa.ai.core.common

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Safe recursive-descent arithmetic & scientific calculator.
 * Never uses dynamic script execution or eval.
 */
object CalculatorEngine {

    fun evaluate(expression: String): Result<Double> {
        val sanitized = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
            .trim()
        if (sanitized.isEmpty()) return Result.failure(IllegalArgumentException("Enter an expression"))
        return runCatching {
            val parser = Parser(sanitized)
            val value = parser.parseExpression()
            parser.skipWhitespace()
            if (!parser.isAtEnd()) {
                throw IllegalArgumentException("Unexpected character '${parser.peek()}' at position ${parser.pos + 1}")
            }
            if (value.isNaN() || value.isInfinite()) {
                throw ArithmeticException("Result is undefined or infinite")
            }
            value
        }
    }

    fun formatResult(value: Double): String {
        return if (value == value.toLong().toDouble() && abs(value) < 1e15) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.8f", value).trimEnd('0').trimEnd('.')
        }
    }

    private class Parser(private val src: String) {
        var pos = 0

        fun isAtEnd(): Boolean = pos >= src.length
        fun peek(): Char = if (isAtEnd()) '\u0000' else src[pos]
        fun consume(): Char = src[pos++]

        fun skipWhitespace() {
            while (!isAtEnd() && src[pos].isWhitespace()) pos++
        }

        fun eat(expected: Char): Boolean {
            skipWhitespace()
            if (peek() == expected) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+') -> x + parseTerm()
                    eat('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                x = when {
                    eat('*') -> x * parsePower()
                    eat('/') -> {
                        val divisor = parsePower()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        x / divisor
                    }
                    eat('%') -> {
                        val mod = parsePower()
                        if (mod == 0.0) throw ArithmeticException("Modulo by zero")
                        x % mod
                    }
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            return if (eat('^')) {
                base.pow(parsePower())
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            skipWhitespace()
            return when {
                eat('+') -> parseUnary()
                eat('-') -> -parseUnary()
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Double {
            skipWhitespace()
            if (eat('(')) {
                val x = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Missing closing parenthesis ')'")
                return x
            }
            if (!isAtEnd() && (peek().isDigit() || peek() == '.')) {
                val start = pos
                while (!isAtEnd() && (peek().isDigit() || peek() == '.')) pos++
                return src.substring(start, pos).toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid number")
            }
            if (!isAtEnd() && peek().isLetter()) {
                val start = pos
                while (!isAtEnd() && peek().isLetter()) pos++
                val name = src.substring(start, pos).lowercase()
                if (name == "pi") return Math.PI
                if (name == "e") return Math.E
                if (!eat('(')) throw IllegalArgumentException("Expected '(' after function '$name'")
                val arg = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Missing ')' after argument of '$name'")
                return when (name) {
                    "sqrt" -> sqrt(arg)
                    "sin" -> sin(Math.toRadians(arg))
                    "cos" -> cos(Math.toRadians(arg))
                    "tan" -> tan(Math.toRadians(arg))
                    "log" -> log10(arg)
                    "ln" -> ln(arg)
                    "abs" -> abs(arg)
                    else -> throw IllegalArgumentException("Unknown function '$name'")
                }
            }
            throw IllegalArgumentException("Unexpected expression near '${src.substring(pos).take(8)}'")
        }
    }
}
