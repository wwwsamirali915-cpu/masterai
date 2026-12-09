package com.example.data.ai

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Safe recursive-descent arithmetic evaluator supporting +, -, *, /, parentheses, and decimals.
 */
object MathEvaluator {
    private val cleanExpressionRegex = Regex("^[0-9+\\-*/().\\s]+$")

    fun tryEvaluate(rawInput: String): Double? {
        val normalized = rawInput
            .lowercase()
            .replace("×", "*")
            .replace("x", "*")
            .replace("÷", "/")
            .replace("plus", "+")
            .replace("minus", "-")
            .replace("times", "*")
            .replace("multiplied by", "*")
            .replace("divided by", "/")
            .replace("जोड़", "+")
            .replace("घटा", "-")
            .replace("गुणा", "*")
            .replace("भाग", "/")
            .replace(Regex("(calculate|what is|kitna hota hai|कितना होता है|बराबर|=|\\?)"), " ")
            .trim()

        if (normalized.isEmpty() || !cleanExpressionRegex.matches(normalized)) return null
        if (!normalized.any { it in listOf('+', '-', '*', '/') }) return null

        return try {
            Parser(normalized).parse()
        } catch (_: Exception) {
            null
        }
    }

    fun formatResult(value: Double): String {
        val bd = BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros()
        return bd.toPlainString()
    }

    private class Parser(private val expr: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < expr.length) expr[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < expr.length) throw IllegalArgumentException("Unexpected character: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        x /= divisor
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            val startPos = pos
            val x: Double
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                x = expr.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Unexpected character")
            }
            return x
        }
    }
}
