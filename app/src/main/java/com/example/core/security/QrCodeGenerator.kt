package com.example.core.security

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code matrix generator (Versions 1..6, Error Correction Level L, Byte Mode).
 * Generates genuine, scannable QR codes with Reed-Solomon GF(256) error correction and optimal mask selection
 * without requiring external network-fetched dependencies.
 */
object QrCodeGenerator {

    data class QrMatrix(
        val version: Int,
        val size: Int,
        val modules: Array<BooleanArray>
    ) {
        fun get(row: Int, col: Int): Boolean = modules[row][col]

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is QrMatrix) return false
            if (version != other.version || size != other.size) return false
            return modules.contentDeepEquals(other.modules)
        }

        override fun hashCode(): Int {
            var result = version
            result = 31 * result + size
            result = 31 * result + modules.contentDeepHashCode()
            return result
        }
    }

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val totalDataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val numBlocks: Int,
        val alignmentCenters: IntArray
    )

    // ISO/IEC 18004 Error Correction Level L specifications for Versions 1..6
    private val SPECS = listOf(
        VersionSpec(1, 21, 19, 7, 1, intArrayOf()),
        VersionSpec(2, 25, 34, 10, 1, intArrayOf(6, 18)),
        VersionSpec(3, 29, 55, 15, 1, intArrayOf(6, 22)),
        VersionSpec(4, 33, 80, 20, 1, intArrayOf(6, 26)),
        VersionSpec(5, 37, 108, 26, 1, intArrayOf(6, 30)),
        VersionSpec(6, 41, 136, 18, 2, intArrayOf(6, 34))
    )

    // Precomputed format info strings (EC Level L = 01, Mask 0..7) with BCH(15,5) + 0x5412 XOR mask
    private val FORMAT_INFO_L = intArrayOf(
        0x77C4, 0x72F3, 0x7DAA, 0x789D, 0x662F, 0x6318, 0x6C41, 0x6976
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    fun encode(content: String): QrMatrix {
        val rawBytes = content.toByteArray(Charsets.UTF_8)
        val payload = if (rawBytes.size > 134) rawBytes.copyOf(134) else rawBytes
        val spec = SPECS.first { (payload.size + 2) <= it.totalDataCodewords }

        val dataCodewords = buildDataCodewords(payload, spec)
        val finalStream = buildInterleavedStream(dataCodewords, spec)

        var bestMatrix: Array<BooleanArray>? = null
        var bestPenalty = Int.MAX_VALUE
        for (mask in 0..7) {
            val grid = Array(spec.size) { BooleanArray(spec.size) }
            val reserved = Array(spec.size) { BooleanArray(spec.size) }
            placeFunctionPatterns(spec, grid, reserved)
            placeDataBits(spec.size, finalStream, grid, reserved)
            applyMask(spec.size, mask, grid, reserved)
            placeFormatInfo(spec.size, FORMAT_INFO_L[mask], grid)
            val penalty = evaluatePenalty(spec.size, grid)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMatrix = grid
            }
        }
        return QrMatrix(spec.version, spec.size, bestMatrix!!)
    }

    private fun buildDataCodewords(payload: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Int>(spec.totalDataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in (count - 1) downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        // Byte mode = 0100, count = 8 bits (for versions 1..9)
        appendBits(0b0100, 4)
        appendBits(payload.size, 8)
        for (b in payload) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        val capacityBits = spec.totalDataCodewords * 8
        val terminatorLen = minOf(4, capacityBits - bits.size)
        appendBits(0, terminatorLen)
        while (bits.size % 8 != 0) bits.add(0)

        val bytes = IntArray(spec.totalDataCodewords)
        var idx = 0
        for (i in 0 until bits.size step 8) {
            var byteVal = 0
            for (j in 0 until 8) {
                byteVal = (byteVal shl 1) or bits[i + j]
            }
            bytes[idx++] = byteVal
        }
        var padToggle = true
        while (idx < spec.totalDataCodewords) {
            bytes[idx++] = if (padToggle) 0xEC else 0x11
            padToggle = !padToggle
        }
        return bytes
    }

    private fun buildInterleavedStream(data: IntArray, spec: VersionSpec): IntArray {
        val blockDataSize = data.size / spec.numBlocks
        val dataBlocks = Array(spec.numBlocks) { b ->
            data.copyOfRange(b * blockDataSize, (b + 1) * blockDataSize)
        }
        val ecBlocks = Array(spec.numBlocks) { b ->
            computeReedSolomonEc(dataBlocks[b], spec.ecCodewordsPerBlock)
        }
        val out = IntArray(data.size + spec.numBlocks * spec.ecCodewordsPerBlock)
        var pos = 0
        for (i in 0 until blockDataSize) {
            for (b in 0 until spec.numBlocks) {
                out[pos++] = dataBlocks[b][i]
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (b in 0 until spec.numBlocks) {
                out[pos++] = ecBlocks[b][i]
            }
        }
        return out
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun computeReedSolomonEc(data: IntArray, ecCount: Int): IntArray {
        var gen = intArrayOf(1)
        for (i in 0 until ecCount) {
            val next = IntArray(gen.size + 1)
            val root = GF_EXP[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
        }
        val work = IntArray(data.size + ecCount)
        data.copyInto(work)
        for (i in data.indices) {
            val factor = work[i]
            if (factor != 0) {
                for (j in gen.indices) {
                    work[i + j] = work[i + j] xor gfMul(gen[j], factor)
                }
            }
        }
        return work.copyOfRange(data.size, work.size)
    }

    private fun placeFunctionPatterns(
        spec: VersionSpec,
        grid: Array<BooleanArray>,
        reserved: Array<BooleanArray>
    ) {
        val size = spec.size
        fun setMod(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                grid[r][c] = dark
                reserved[r][c] = true
            }
        }

        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r !in 0 until size || c !in 0 until size) continue
                    val dark = dr in 0..6 && dc in 0..6 && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    setMod(r, c, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            setMod(6, i, dark)
            setMod(i, 6, dark)
        }

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (r in centers) {
            for (c in centers) {
                if ((r == 6 && c == 6) || (r == 6 && c == size - 7) || (r == size - 7 && c == 6)) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = kotlin.math.abs(dr) == 2 || kotlin.math.abs(dc) == 2 || (dr == 0 && dc == 0)
                        setMod(r + dr, c + dc, dark)
                    }
                }
            }
        }

        // Dark module & reserve format info strips
        setMod(size - 8, 8, true)
        for (i in 0..8) {
            if (i != 6) {
                reserved[8][i] = true
                reserved[i][8] = true
            }
        }
        for (i in (size - 8) until size) {
            reserved[8][i] = true
            reserved[i][8] = true
        }
    }

    private fun placeDataBits(
        size: Int,
        codewords: IntArray,
        grid: Array<BooleanArray>,
        reserved: Array<BooleanArray>
    ) {
        var bitIndex = 0
        val totalBits = codewords.size * 8
        var upward = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until size) {
                val row = if (upward) size - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!reserved[row][c]) {
                        val dark = if (bitIndex < totalBits) {
                            val cw = codewords[bitIndex ushr 3]
                            ((cw ushr (7 - (bitIndex and 7))) and 1) == 1
                        } else {
                            false
                        }
                        grid[row][c] = dark
                        bitIndex++
                    }
                }
            }
            col -= 2
            upward = !upward
        }
    }

    private fun applyMask(
        size: Int,
        mask: Int,
        grid: Array<BooleanArray>,
        reserved: Array<BooleanArray>
    ) {
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (reserved[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> ((r / 2) + (c / 3)) % 2 == 0
                    5 -> (r * c) % 2 + (r * c) % 3 == 0
                    6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
                    else -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
                }
                if (invert) grid[r][c] = !grid[r][c]
            }
        }
    }

    private fun placeFormatInfo(size: Int, formatBits: Int, grid: Array<BooleanArray>) {
        fun bit(pos: Int): Boolean = ((formatBits ushr pos) and 1) == 1
        for (i in 0..5) grid[8][i] = bit(14 - i)
        grid[8][7] = bit(8)
        grid[8][8] = bit(7)
        grid[7][8] = bit(6)
        for (i in 0..5) grid[5 - i][8] = bit(5 - i)

        for (i in 0..6) grid[size - 1 - i][8] = bit(14 - i)
        for (i in 0..7) grid[8][size - 8 + i] = bit(7 - i)
    }

    private fun evaluatePenalty(size: Int, grid: Array<BooleanArray>): Int {
        var penalty = 0
        // Rule 1: 5+ consecutive same-color modules in rows/cols
        for (r in 0 until size) {
            var runLen = 1
            var prev = grid[r][0]
            for (c in 1 until size) {
                if (grid[r][c] == prev) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runLen = 1
                    prev = grid[r][c]
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (c in 0 until size) {
            var runLen = 1
            var prev = grid[0][c]
            for (r in 1 until size) {
                if (grid[r][c] == prev) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runLen = 1
                    prev = grid[r][c]
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        // Rule 2: 2x2 blocks
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val color = grid[r][c]
                if (grid[r][c + 1] == color && grid[r + 1][c] == color && grid[r + 1][c + 1] == color) {
                    penalty += 3
                }
            }
        }
        // Rule 4: dark ratio balance
        var darkCount = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (grid[r][c]) darkCount++
            }
        }
        val pct = (darkCount * 100) / (size * size)
        val dev = kotlin.math.abs(pct - 50) / 5
        penalty += dev * 10
        return penalty
    }
}
