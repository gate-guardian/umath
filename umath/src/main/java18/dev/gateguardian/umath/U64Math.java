// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

/** Java 18+ provides all three operations with primitive implementations. */
final class U64Math {
    private U64Math() {}

    static long mulHigh(long x, long y) {
        return Math.unsignedMultiplyHigh(x, y);
    }

    static long div(long dividend, long divisor) {
        return Long.divideUnsigned(dividend, divisor);
    }

    static long rem(long dividend, long divisor) {
        return Long.remainderUnsigned(dividend, divisor);
    }
}
