/*
 * OneCraft — Pure Kotlin Offline Math Solver for NoteCraft
 * Copyright (C) 2025-2026 Tanmay Datta
 * Supports arithmetic, powers (^), sqrt, sin/cos/tan/log/ln/abs, pi, e, and trailing '=' auto-solve.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import java.util.Locale
import kotlin.math.E
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object MathExpressionSolver {

    fun evaluate(expression: String): Double? =
        OneCraftCoreBridge.evaluateMathExpression(expression) {
            evaluateKotlin(expression)
        }

    private fun evaluateKotlin(expression: String): Double? {
        val cleaned = expression
            .trim()
            .removeSuffix("=")
            .replace("×", "*")
            .replace("÷", "/")
            .replace(" ", "")
            .lowercase(Locale.US)
        if (cleaned.isBlank()) return null

        return runCatching {
            val parser = object {
                var pos = 0

                fun parseExpr(): Double {
                    var x = parseTerm()
                    while (pos < cleaned.length) {
                        when (cleaned[pos]) {
                            '+' -> { pos++; x += parseTerm() }
                            '-' -> { pos++; x -= parseTerm() }
                            else -> return x
                        }
                    }
                    return x
                }

                fun parseTerm(): Double {
                    var x = parsePower()
                    while (pos < cleaned.length) {
                        when (cleaned[pos]) {
                            '*' -> { pos++; x *= parsePower() }
                            '/' -> {
                                pos++
                                val d = parsePower()
                                if (d == 0.0) error("Division by zero")
                                x /= d
                            }
                            '%' -> { pos++; x %= parsePower() }
                            else -> return x
                        }
                    }
                    return x
                }

                fun parsePower(): Double {
                    var x = parseFactor()
                    if (pos < cleaned.length && cleaned[pos] == '^') {
                        pos++
                        x = x.pow(parsePower())
                    }
                    return x
                }

                fun parseFactor(): Double {
                    if (pos < cleaned.length && cleaned[pos] == '+') {
                        pos++; return parseFactor()
                    }
                    if (pos < cleaned.length && cleaned[pos] == '-') {
                        pos++; return -parseFactor()
                    }
                    if (pos < cleaned.length && cleaned[pos] == '(') {
                        pos++
                        val x = parseExpr()
                        if (pos >= cleaned.length || cleaned[pos] != ')') error("Missing ')'")
                        pos++
                        return x
                    }
                    val start = pos
                    if (pos < cleaned.length && (cleaned[pos].isDigit() || cleaned[pos] == '.')) {
                        while (pos < cleaned.length && (cleaned[pos].isDigit() || cleaned[pos] == '.')) pos++
                        return cleaned.substring(start, pos).toDouble()
                    }
                    if (pos < cleaned.length && cleaned[pos].isLetter()) {
                        while (pos < cleaned.length && cleaned[pos].isLetter()) pos++
                        val ident = cleaned.substring(start, pos)
                        if (ident == "pi") return PI
                        if (ident == "e") return E
                        if (pos >= cleaned.length || cleaned[pos] != '(') error("Unknown identifier: $ident")
                        pos++ // '('
                        val arg = parseExpr()
                        if (pos >= cleaned.length || cleaned[pos] != ')') error("Missing ')'")
                        pos++ // ')'
                        return when (ident) {
                            "sqrt" -> sqrt(arg)
                            "abs" -> abs(arg)
                            "sin" -> sin(Math.toRadians(arg))
                            "cos" -> cos(Math.toRadians(arg))
                            "tan" -> tan(Math.toRadians(arg))
                            "log" -> log10(arg)
                            "ln" -> ln(arg)
                            else -> error("Unknown function: $ident")
                        }
                    }
                    error("Unexpected character")
                }
            }
            val result = parser.parseExpr()
            if (parser.pos != cleaned.length || result.isNaN() || result.isInfinite()) null else result
        }.getOrNull()
    }

    fun formatResult(value: Double): String {
        val rounded = value.toLong()
        return if (abs(value - rounded.toDouble()) < 1e-9) {
            rounded.toString()
        } else {
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun solveAllLines(markdown: String): String =
        OneCraftCoreBridge.solveMathLines(markdown) {
            markdown.lines().joinToString("\n") { line ->
                val trimmed = line.trimEnd()
                if (trimmed.endsWith("=") && trimmed.length > 1) {
                    val expr = trimmed.dropLast(1).trim()
                    val sepIdx = maxOf(expr.lastIndexOf(':'), expr.lastIndexOf('='))
                    val value = evaluate(expr) ?: if (sepIdx >= 0 && sepIdx + 1 < expr.length) {
                        evaluate(expr.substring(sepIdx + 1).trim())
                    } else {
                        null
                    }
                    if (value != null) "$trimmed ${formatResult(value)}" else line
                } else {
                    line
                }
            }
        }
}
