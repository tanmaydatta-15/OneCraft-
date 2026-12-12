/*
 * OneCraft — Pure Kotlin Offline QR Code Matrix Encoder (Zero External Dependencies)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Generates standard QR Code matrices (Version 2–4, Byte mode, Error Correction L)
 * with GF(256) Reed-Solomon parity, finder/alignment/timing patterns, and format bits
 * for offline QR Code PDF stamps in Stirling PDF tools.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge

data class QrCodeMatrix(
    val size: Int,
    val modules: BooleanArray
) {
    fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

object OfflineQrMatrixEncoder {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val alignmentCenters: IntArray
    )

    // Standard ISO/IEC 18004 Level-L single-block versions (up to 78 UTF-8 bytes)
    private val SPECS = listOf(
        VersionSpec(version = 2, size = 25, dataCodewords = 34, ecCodewords = 10, alignmentCenters = intArrayOf(6, 18)),
        VersionSpec(version = 3, size = 29, dataCodewords = 55, ecCodewords = 15, alignmentCenters = intArrayOf(6, 22)),
        VersionSpec(version = 4, size = 33, dataCodewords = 80, ecCodewords = 20, alignmentCenters = intArrayOf(6, 26))
    )

    fun encode(text: String): QrCodeMatrix =
        OneCraftCoreBridge.encodeQrMatrix(text) {
            encodeKotlin(text)
        }

    private fun encodeKotlin(text: String): QrCodeMatrix {
        val rawBytes = text.trim().ifEmpty { "OneCraft" }.toByteArray(Charsets.UTF_8)
        val payload = if (rawBytes.size > 76) rawBytes.copyOf(76) else rawBytes
        val spec = SPECS.firstOrNull { payload.size + 2 <= it.dataCodewords } ?: SPECS.last()

        val bits = ArrayList<Boolean>(spec.dataCodewords * 8)
        // Byte mode indicator: 0100
        appendBits(bits, 0b0100, 4)
        // Character count (8 bits for versions 1..9)
        appendBits(bits, payload.size, 8)
        payload.forEach { b -> appendBits(bits, b.toInt() and 0xFF, 8) }

        val maxDataBits = spec.dataCodewords * 8
        // Terminator (up to 4 zeros)
        repeat(minOf(4, maxDataBits - bits.size)) { bits.add(false) }
        // Pad to byte boundary
        while (bits.size % 8 != 0) bits.add(false)

        val dataBytes = IntArray(spec.dataCodewords)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < spec.dataCodewords) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or if (bits[i + b]) 1 else 0
            }
            dataBytes[byteIdx++] = v
            i += 8
        }
        // Standard pad codewords 0xEC, 0x11
        var toggle = true
        while (byteIdx < spec.dataCodewords) {
            dataBytes[byteIdx++] = if (toggle) 0xEC else 0x11
            toggle = !toggle
        }

        val ecBytes = computeReedSolomon(dataBytes, spec.ecCodewords)
        val allCodewords = IntArray(dataBytes.size + ecBytes.size)
        System.arraycopy(dataBytes, 0, allCodewords, 0, dataBytes.size)
        System.arraycopy(ecBytes, 0, allCodewords, dataBytes.size, ecBytes.size)

        val n = spec.size
        val modules = BooleanArray(n * n)
        val isFunction = BooleanArray(n * n)

        fun setFunc(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until n && y in 0 until n) {
                modules[y * n + x] = dark
                isFunction[y * n + x] = true
            }
        }

        // Finder patterns + separators
        drawFinder(0, 0, n, ::setFunc)
        drawFinder(n - 7, 0, n, ::setFunc)
        drawFinder(0, n - 7, n, ::setFunc)

        // Timing patterns
        for (idx in 8 until n - 8) {
            val dark = idx % 2 == 0
            setFunc(idx, 6, dark)
            setFunc(6, idx, dark)
        }

        // Alignment pattern (bottom-right for versions 2..4)
        val ac = spec.alignmentCenters.last()
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                setFunc(ac + dx, ac + dy, dist != 1)
            }
        }

        // Dark module
        setFunc(8, n - 8, true)

        // Reserve format info strips
        for (k in 0..8) {
            if (k != 6) {
                if (!isFunction[8 * n + k]) isFunction[8 * n + k] = true
                if (!isFunction[k * n + 8]) isFunction[k * n + 8] = true
            }
        }
        for (k in 0 until 8) {
            if (!isFunction[8 * n + (n - 1 - k)]) isFunction[8 * n + (n - 1 - k)] = true
        }
        for (k in 0 until 7) {
            if (!isFunction[(n - 1 - k) * n + 8]) isFunction[(n - 1 - k) * n + 8] = true
        }

        // Place data + EC bits in standard 2-column upward/downward zigzag
        val streamBits = BooleanArray(allCodewords.size * 8)
        for (cwIdx in allCodewords.indices) {
            val v = allCodewords[cwIdx]
            for (bit in 0 until 8) {
                streamBits[cwIdx * 8 + bit] = ((v ushr (7 - bit)) and 1) != 0
            }
        }

        var bitPos = 0
        var upward = true
        var col = n - 1
        while (col >= 1) {
            if (col == 6) col-- // Skip vertical timing column
            for (step in 0 until n) {
                val y = if (upward) n - 1 - step else step
                for (dx in 0..1) {
                    val x = col - dx
                    if (!isFunction[y * n + x]) {
                        val bit = if (bitPos < streamBits.size) streamBits[bitPos++] else false
                        // Apply mask pattern 0: (x + y) % 2 == 0
                        val masked = if ((x + y) % 2 == 0) !bit else bit
                        modules[y * n + x] = masked
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Write Format Information for EC Level L (01) + Mask 0 (000) -> 15-bit BCH + mask 0x5412 = 0x77C4
        val formatBits = 0x77C4
        for (k in 0..5) {
            val bit = ((formatBits ushr k) and 1) != 0
            modules[k * n + 8] = bit
        }
        modules[7 * n + 8] = ((formatBits ushr 6) and 1) != 0
        modules[8 * n + 8] = ((formatBits ushr 7) and 1) != 0
        modules[8 * n + 7] = ((formatBits ushr 8) and 1) != 0
        for (k in 9..14) {
            val bit = ((formatBits ushr k) and 1) != 0
            modules[8 * n + (14 - k)] = bit
        }
        for (k in 0..7) {
            val bit = ((formatBits ushr k) and 1) != 0
            modules[8 * n + (n - 1 - k)] = bit
        }
        for (k in 8..14) {
            val bit = ((formatBits ushr k) and 1) != 0
            modules[(n - 15 + k) * n + 8] = bit
        }

        return QrCodeMatrix(size = n, modules = modules)
    }

    fun renderQrBitmap(
        text: String,
        pixelSize: Int = 360,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE
    ): Bitmap {
        val qr = encode(text)
        val quiet = 2
        val totalModules = qr.size + quiet * 2
        val cellPx = (pixelSize / totalModules).coerceAtLeast(4)
        val finalSize = totalModules * cellPx
        val bmp = Bitmap.createBitmap(finalSize, finalSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(backgroundColor)
        val paint = Paint().apply {
            color = foregroundColor
            style = Paint.Style.FILL
            isAntiAlias = false
        }
        for (y in 0 until qr.size) {
            for (x in 0 until qr.size) {
                if (qr.get(x, y)) {
                    val left = ((x + quiet) * cellPx).toFloat()
                    val top = ((y + quiet) * cellPx).toFloat()
                    canvas.drawRect(left, top, left + cellPx, top + cellPx, paint)
                }
            }
        }
        return bmp
    }

    private fun drawFinder(x0: Int, y0: Int, n: Int, setFunc: (Int, Int, Boolean) -> Unit) {
        for (dy in -1..7) {
            for (dx in -1..7) {
                val x = x0 + dx
                val y = y0 + dy
                if (x in 0 until n && y in 0 until n) {
                    val inOuter = dx in 0..6 && dy in 0..6
                    val dark = inOuter && (
                        dx == 0 || dx == 6 || dy == 0 || dy == 6 ||
                            (dx in 2..4 && dy in 2..4)
                        )
                    setFunc(x, y, dark)
                }
            }
        }
    }

    private fun appendBits(dest: MutableList<Boolean>, value: Int, bitCount: Int) {
        for (i in bitCount - 1 downTo 0) {
            dest.add(((value ushr i) and 1) != 0)
        }
    }

    private fun computeReedSolomon(data: IntArray, degree: Int): IntArray {
        val poly = IntArray(degree)
        poly[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                poly[j] = gfMultiply(poly[j], root)
                if (j + 1 < degree) {
                    poly[j] = poly[j] xor poly[j + 1]
                }
            }
            root = gfMultiply(root, 0x02)
        }
        val rem = IntArray(degree)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, degree - 1)
            rem[degree - 1] = 0
            for (j in 0 until degree) {
                rem[j] = rem[j] xor gfMultiply(poly[j], factor)
            }
        }
        return rem
    }

    private fun gfMultiply(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }
}
