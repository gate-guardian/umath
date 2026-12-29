// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

/** Java 18+ provides all three operations with primitive implementations. */
final class UnsignedLongMath {
    private UnsignedLongMath() {}

    static long multiplyHigh(long x, long y) {
        return Math.unsignedMultiplyHigh(x, y);
    }

    static long divide(long dividend, long divisor) {
        return Long.divideUnsigned(dividend, divisor);
    }

    static long remainder(long dividend, long divisor) {
        return Long.remainderUnsigned(dividend, divisor);
    }
}
