package com.careycarroll.gymclubidle.domain

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Arbitrary-scale idle game number represented in normalized scientific notation:
 * value = mantissa * 10^exponent, where 1.0 <= abs(mantissa) < 10.0 (or 0.0, 0 for zero).
 */
@Serializable
data class BigNum(
    val mantissa: Double,
    val exponent: Int
) : Comparable<BigNum> {

    val isZero: Boolean get() = mantissa == 0.0

    operator fun plus(other: BigNum): BigNum {
        if (isZero) return other
        if (other.isZero) return this
        val diff = exponent - other.exponent
        if (diff > 15) return this
        if (diff < -15) return other
        return if (diff >= 0) {
            of(mantissa + other.mantissa * 10.0.pow(-diff), exponent)
        } else {
            of(other.mantissa + mantissa * 10.0.pow(diff), other.exponent)
        }
    }

    operator fun minus(other: BigNum): BigNum {
        if (other.isZero) return this
        return this + BigNum(-other.mantissa, other.exponent)
    }

    fun coerceAtLeastZero(): BigNum = if (mantissa < 0.0) ZERO else this

    operator fun times(other: BigNum): BigNum {
        if (isZero || other.isZero) return ZERO
        return of(mantissa * other.mantissa, exponent + other.exponent)
    }

    operator fun times(factor: Double): BigNum {
        if (isZero || factor == 0.0) return ZERO
        return of(mantissa * factor, exponent)
    }

    operator fun div(other: BigNum): BigNum {
        require(!other.isZero) { "Division by zero" }
        if (isZero) return ZERO
        return of(mantissa / other.mantissa, exponent - other.exponent)
    }

    operator fun div(divisor: Double): BigNum {
        require(divisor != 0.0) { "Division by zero" }
        if (isZero) return ZERO
        return of(mantissa / divisor, exponent)
    }

    override fun compareTo(other: BigNum): Int {
        if (isZero && other.isZero) return 0
        if (isZero) return if (other.mantissa > 0) -1 else 1
        if (other.isZero) return if (mantissa > 0) 1 else -1
        if (mantissa > 0 && other.mantissa < 0) return 1
        if (mantissa < 0 && other.mantissa > 0) return -1
        val sign = if (mantissa > 0) 1 else -1
        return when {
            exponent != other.exponent -> sign * exponent.compareTo(other.exponent)
            else -> mantissa.compareTo(other.mantissa)
        }
    }

    fun toDouble(): Double {
        if (isZero) return 0.0
        return mantissa * 10.0.pow(exponent)
    }

    fun format(decimals: Int = 2): String {
        if (isZero) return "0"
        if (exponent < 3) {
            val raw = toDouble()
            return if (raw < 10.0 && raw != floor(raw)) {
                "%.1f".format(raw)
            } else {
                raw.toLong().toString()
            }
        }
        val group = exponent / 3
        val rem = exponent % 3
        val scaled = mantissa * 10.0.pow(rem)
        return if (group < SUFFIXES.size) {
            val pattern = "%.${decimals}f %s"
            pattern.format(scaled, SUFFIXES[group]).trim()
        } else {
            "%.${decimals}fe%d".format(mantissa, exponent)
        }
    }

    companion object {
        val ZERO = BigNum(0.0, 0)
        val ONE = BigNum(1.0, 0)

        private val SUFFIXES = listOf(
            "", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc"
        )

        fun of(value: Double): BigNum {
            if (value == 0.0 || value.isNaN()) return ZERO
            if (value.isInfinite()) return BigNum(9.99, 308)
            val exp = floor(log10(abs(value))).toInt()
            val mant = value / 10.0.pow(exp)
            return of(mant, exp)
        }

        fun of(mantissa: Double, exponent: Int): BigNum {
            if (mantissa == 0.0 || mantissa.isNaN()) return ZERO
            var m = mantissa
            var e = exponent
            val shift = floor(log10(abs(m))).toInt()
            if (shift != 0) {
                m /= 10.0.pow(shift)
                e += shift
            }
            if (abs(m) >= 10.0) {
                m /= 10.0
                e += 1
            } else if (abs(m) < 1.0) {
                m *= 10.0
                e -= 1
            }
            return BigNum(m, e)
        }

        fun max(a: BigNum, b: BigNum): BigNum = if (a >= b) a else b
    }
}
