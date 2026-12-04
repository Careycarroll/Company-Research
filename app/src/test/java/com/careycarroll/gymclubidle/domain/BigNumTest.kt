package com.careycarroll.gymclubidle.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BigNumTest {

    @Test
    fun `normalizes values and compares accurately`() {
        val a = BigNum.of(1_500.0)
        val b = BigNum.of(2_500.0)
        assertEquals(1.5, a.mantissa, 1e-6)
        assertEquals(3, a.exponent)
        assertTrue(b > a)
        assertEquals("4.00 K", (a + b).format())
    }

    @Test
    fun `formats suffixes up to scientific notation`() {
        assertEquals("0", BigNum.ZERO.format())
        assertEquals("42", BigNum.of(42.0).format())
        assertEquals("1.25 K", BigNum.of(1_250.0).format())
        assertEquals("4.80 Qa", BigNum.of(4.8, 15).format())
        assertEquals("3.10e42", BigNum.of(3.1, 42).format())
    }

    @Test
    fun `subtraction clamps at zero when coerced`() {
        val diff = (BigNum.of(10.0) - BigNum.of(25.0)).coerceAtLeastZero()
        assertEquals(BigNum.ZERO, diff)
    }
}
