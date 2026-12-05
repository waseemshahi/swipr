package com.shahi.swipr.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Pure-Kotlin offline ISO/IEC 18004 QR Code (Version 4-M, 33x33) renderer for short ASCII payloads.
 */
@Composable
fun SmallQrCode(
    payload: String,
    modifier: Modifier = Modifier,
    darkColor: Color = Color(0xFF111111),
    lightColor: Color = Color.White
) {
    val matrix = remember(payload) { QrVersion4Encoder.encode(payload) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(lightColor)
            .padding(6.dp)
            .semantics { contentDescription = "UPI QR code for $payload" }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val count = matrix.size
            val cellSize = size.minDimension / count.toFloat()
            val offsetX = (size.width - cellSize * count) / 2f
            val offsetY = (size.height - cellSize * count) / 2f

            for (r in 0 until count) {
                for (c in 0 until count) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = darkColor,
                            topLeft = Offset(offsetX + c * cellSize, offsetY + r * cellSize),
                            size = Size(cellSize + 0.4f, cellSize + 0.4f)
                        )
                    }
                }
            }
        }
    }
}

internal object QrVersion4Encoder {
    private const val SIZE = 33
    private const val DATA_CODEWORDS = 64
    private const val BLOCK_DATA_CODEWORDS = 32
    private const val BLOCK_EC_CODEWORDS = 18

    // GF(256) with primitive polynomial x^8 + x^4 + x^3 + x^2 + 1 (0x11D)
    private val expTable = IntArray(512)
    private val logTable = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            expTable[i] = x
            logTable[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) {
                x = x xor 0x11D
            }
        }
        for (i in 255 until 512) {
            expTable[i] = expTable[i - 255]
        }
    }

    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        require(bytes.size <= 62) { "Payload exceeds QR 4-M capacity" }

        val dataCodewords = buildDataCodewords(bytes)
        val block1 = dataCodewords.copyOfRange(0, BLOCK_DATA_CODEWORDS)
        val block2 = dataCodewords.copyOfRange(BLOCK_DATA_CODEWORDS, DATA_CODEWORDS)
        val generator = buildGeneratorPolynomial(BLOCK_EC_CODEWORDS)

        val ec1 = computeReedSolomon(block1, generator)
        val ec2 = computeReedSolomon(block2, generator)

        // Interleave data codewords, then EC codewords
        val finalStream = IntArray(DATA_CODEWORDS + BLOCK_EC_CODEWORDS * 2)
        var idx = 0
        for (i in 0 until BLOCK_DATA_CODEWORDS) {
            finalStream[idx++] = block1[i]
            finalStream[idx++] = block2[i]
        }
        for (i in 0 until BLOCK_EC_CODEWORDS) {
            finalStream[idx++] = ec1[i]
            finalStream[idx++] = ec2[i]
        }

        // Convert to bit stream + 7 remainder bits for Version 4
        val totalBits = finalStream.size * 8 + 7
        val bits = BooleanArray(totalBits)
        for (i in finalStream.indices) {
            val cw = finalStream[i]
            for (b in 0 until 8) {
                bits[i * 8 + b] = ((cw shr (7 - b)) and 1) == 1
            }
        }

        var bestMatrix: Array<BooleanArray>? = null
        var bestPenalty = Int.MAX_VALUE

        for (mask in 0 until 8) {
            val candidate = buildCandidateMatrix(bits, mask)
            val penalty = computePenalty(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMatrix = candidate
            }
        }

        return bestMatrix!!
    }

    private fun buildDataCodewords(bytes: ByteArray): IntArray {
        val bitBuffer = ArrayList<Boolean>(DATA_CODEWORDS * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bitBuffer.add(((value shr i) and 1) == 1)
            }
        }

        // Mode indicator: Byte (0100)
        pushBits(0b0100, 4)
        // Character count (8 bits for version 1..9)
        pushBits(bytes.size, 8)
        for (b in bytes) {
            pushBits(b.toInt() and 0xFF, 8)
        }
        // Terminator up to 4 zeros
        val maxBits = DATA_CODEWORDS * 8
        val terminatorCount = minOf(4, maxBits - bitBuffer.size)
        repeat(terminatorCount) { bitBuffer.add(false) }

        // Pad to byte boundary
        while (bitBuffer.size % 8 != 0) {
            bitBuffer.add(false)
        }

        val result = IntArray(DATA_CODEWORDS)
        val byteLen = bitBuffer.size / 8
        for (i in 0 until byteLen) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or if (bitBuffer[i * 8 + b]) 1 else 0
            }
            result[i] = v
        }

        var padToggle = true
        for (i in byteLen until DATA_CODEWORDS) {
            result[i] = if (padToggle) 0xEC else 0x11
            padToggle = !padToggle
        }
        return result
    }

    private fun gfMultiply(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return expTable[logTable[a] + logTable[b]]
    }

    private fun buildGeneratorPolynomial(ecCount: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until ecCount) {
            val next = IntArray(poly.size + 1)
            val root = expTable[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMultiply(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun computeReedSolomon(data: IntArray, generator: IntArray): IntArray {
        val ecCount = generator.size - 1
        val work = IntArray(data.size + ecCount)
        data.copyInto(work)
        for (i in data.indices) {
            val factor = work[i]
            if (factor != 0) {
                for (j in generator.indices) {
                    work[i + j] = work[i + j] xor gfMultiply(generator[j], factor)
                }
            }
        }
        return work.copyOfRange(data.size, work.size)
    }

    private fun buildCandidateMatrix(bits: BooleanArray, mask: Int): Array<BooleanArray> {
        val matrix = Array(SIZE) { BooleanArray(SIZE) }
        val reserved = Array(SIZE) { BooleanArray(SIZE) }

        fun setReserved(r: Int, c: Int, value: Boolean) {
            matrix[r][c] = value
            reserved[r][c] = true
        }

        fun placeFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr !in 0 until SIZE || cc !in 0 until SIZE) continue
                    val dark = if (r in 0..6 && c in 0..6) {
                        r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                    } else {
                        false
                    }
                    setReserved(rr, cc, dark)
                }
            }
        }

        placeFinder(0, 0)
        placeFinder(0, SIZE - 7)
        placeFinder(SIZE - 7, 0)

        // Version 4 single alignment pattern at (26, 26)
        for (r in -2..2) {
            for (c in -2..2) {
                val dark = r == -2 || r == 2 || c == -2 || c == 2 || (r == 0 && c == 0)
                setReserved(26 + r, 26 + c, dark)
            }
        }

        // Timing patterns
        for (i in 8 until SIZE - 8) {
            val dark = (i % 2) == 0
            setReserved(6, i, dark)
            setReserved(i, 6, dark)
        }

        // Dark module
        setReserved(SIZE - 8, 8, true)

        // Reserve format info cells before placing data
        for (i in 0..8) {
            if (i != 6) {
                reserved[8][i] = true
                reserved[i][8] = true
            }
        }
        for (i in SIZE - 8 until SIZE) {
            reserved[8][i] = true
        }
        for (i in SIZE - 7 until SIZE) {
            reserved[i][8] = true
        }

        // Place data bits in zig-zag columns right-to-left
        var bitIndex = 0
        var col = SIZE - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col-- // Skip vertical timing column
            for (step in 0 until SIZE) {
                val row = if (upward) SIZE - 1 - step else step
                for (dc in 0..1) {
                    val cc = col - dc
                    if (!reserved[row][cc]) {
                        val rawBit = if (bitIndex < bits.size) bits[bitIndex++] else false
                        val masked = rawBit xor maskCondition(mask, row, cc)
                        matrix[row][cc] = masked
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Place format info (ECC M = 0b00, 3-bit mask)
        val formatBits = computeFormatInfo(eccBits = 0b00, mask = mask)
        for (i in 0..5) {
            val bit = ((formatBits shr (14 - i)) and 1) == 1
            matrix[8][i] = bit
            matrix[SIZE - 1 - i][8] = bit
        }
        matrix[8][7] = ((formatBits shr 8) and 1) == 1
        matrix[8][8] = ((formatBits shr 7) and 1) == 1
        matrix[7][8] = ((formatBits shr 6) and 1) == 1

        matrix[SIZE - 7][8] = ((formatBits shr 8) and 1) == 1
        for (i in 0..7) {
            val bit = ((formatBits shr i) and 1) == 1
            matrix[8][SIZE - 1 - i] = bit
            if (i < 6) {
                matrix[i][8] = bit
            }
        }

        return matrix
    }

    private fun maskCondition(mask: Int, r: Int, c: Int): Boolean {
        return when (mask) {
            0 -> (r + c) % 2 == 0
            1 -> r % 2 == 0
            2 -> c % 3 == 0
            3 -> (r + c) % 3 == 0
            4 -> ((r / 2) + (c / 3)) % 2 == 0
            5 -> ((r * c) % 2) + ((r * c) % 3) == 0
            6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
            7 -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
            else -> false
        }
    }

    private fun computeFormatInfo(eccBits: Int, mask: Int): Int {
        val data = (eccBits shl 3) or mask
        var d = data shl 10
        val poly = 0b10100110111
        for (bit in 14 downTo 10) {
            if (((d shr bit) and 1) == 1) {
                d = d xor (poly shl (bit - 10))
            }
        }
        return ((data shl 10) or d) xor 0b101010000010010
    }

    private fun computePenalty(matrix: Array<BooleanArray>): Int {
        var penalty = 0

        // Rule 1: 5+ consecutive same-color modules in row/col
        for (r in 0 until SIZE) {
            var runLen = 1
            for (c in 1 until SIZE) {
                if (matrix[r][c] == matrix[r][c - 1]) {
                    runLen++
                    if (runLen == 5) penalty += 3 else if (runLen > 5) penalty += 1
                } else {
                    runLen = 1
                }
            }
        }
        for (c in 0 until SIZE) {
            var runLen = 1
            for (r in 1 until SIZE) {
                if (matrix[r][c] == matrix[r - 1][c]) {
                    runLen++
                    if (runLen == 5) penalty += 3 else if (runLen > 5) penalty += 1
                } else {
                    runLen = 1
                }
            }
        }

        // Rule 2: 2x2 blocks of same color
        for (r in 0 until SIZE - 1) {
            for (c in 0 until SIZE - 1) {
                val color = matrix[r][c]
                if (matrix[r][c + 1] == color && matrix[r + 1][c] == color && matrix[r + 1][c + 1] == color) {
                    penalty += 3
                }
            }
        }

        // Rule 4: Balance of dark modules
        var darkCount = 0
        for (r in 0 until SIZE) {
            for (c in 0 until SIZE) {
                if (matrix[r][c]) darkCount++
            }
        }
        val percent = (darkCount * 100) / (SIZE * SIZE)
        val prev5 = (percent / 5) * 5
        val next5 = prev5 + 5
        penalty += minOf(kotlin.math.abs(prev5 - 50) / 5, kotlin.math.abs(next5 - 50) / 5) * 10

        return penalty
    }
}
