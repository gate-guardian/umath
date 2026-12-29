// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import dev.gateguardian.umath.annotation.Unsigned;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Unsigned arithmetic, bit operations and I/O on primitive integer bit patterns.
 *
 * <p>Use operands of the same width. Given a {@code byte b}, {@code div(b, (byte) 2)}
 * uses 8-bit arithmetic. Passing {@code 2} instead selects the {@code int} overload
 * and sign-extends {@code b}. To widen explicitly, use {@link #toUnsignedInt(byte)}
 * or {@link #toUnsignedLong(int)}.
 *
 * <p>Addition, subtraction and multiplication use explicit overflow semantics.
 * <ul>
 *   <li>{@code wrapping*} &mdash; modular arithmetic modulo 2<sup>W</sup>.</li>
 *   <li>{@code saturating*} &mdash; clamps results to {@code [0, MAX]}.</li>
 *   <li>{@code strict*} &mdash; throws {@link ArithmeticException} on overflow or underflow.</li>
 *   <li>{@code checked*} &mdash; widens {@code byte}/{@code short} to {@code int} (sentinel
 *       {@code -1}) and {@code int} to {@code long} (sentinel {@code -1L}).</li>
 * </ul>
 *
 * <p>Binary readers such as {@link #readU32BE(byte[], int)} and text parsers such as
 * {@link #parseU32(CharSequence)} return raw bits marked with {@link Unsigned}.
 * Use {@link #toUnsignedString(int)} to format them. All {@link ByteBuffer} operations
 * use absolute offsets and preserve the position, limit and byte order of the buffer.
 */
public final class UMath {
    private UMath() {}

    /** Returns {@code (a + b) mod 2^8}. */
    public static @Unsigned byte wrappingAdd(@Unsigned byte a, @Unsigned byte b) {
        return (byte) (a + b);
    }

    /** Returns {@code (a + b) mod 2^16}. */
    public static @Unsigned short wrappingAdd(@Unsigned short a, @Unsigned short b) {
        return (short) (a + b);
    }

    /** Returns {@code (a + b) mod 2^32}. */
    public static @Unsigned int wrappingAdd(@Unsigned int a, @Unsigned int b) {
        return a + b;
    }

    /** Returns {@code (a + b) mod 2^64}. */
    public static @Unsigned long wrappingAdd(@Unsigned long a, @Unsigned long b) {
        return a + b;
    }

    /** Returns {@code (a - b) mod 2^8}. */
    public static @Unsigned byte wrappingSub(@Unsigned byte a, @Unsigned byte b) {
        return (byte) (a - b);
    }

    /** Returns {@code (a - b) mod 2^16}. */
    public static @Unsigned short wrappingSub(@Unsigned short a, @Unsigned short b) {
        return (short) (a - b);
    }

    /** Returns {@code (a - b) mod 2^32}. */
    public static @Unsigned int wrappingSub(@Unsigned int a, @Unsigned int b) {
        return a - b;
    }

    /** Returns {@code (a - b) mod 2^64}. */
    public static @Unsigned long wrappingSub(@Unsigned long a, @Unsigned long b) {
        return a - b;
    }

    /** Returns {@code (a * b) mod 2^8}. */
    public static @Unsigned byte wrappingMul(@Unsigned byte a, @Unsigned byte b) {
        return (byte) (a * b);
    }

    /** Returns {@code (a * b) mod 2^16}. */
    public static @Unsigned short wrappingMul(@Unsigned short a, @Unsigned short b) {
        return (short) (a * b);
    }

    /** Returns {@code (a * b) mod 2^32}. */
    public static @Unsigned int wrappingMul(@Unsigned int a, @Unsigned int b) {
        return a * b;
    }

    /** Returns {@code (a * b) mod 2^64}. */
    public static @Unsigned long wrappingMul(@Unsigned long a, @Unsigned long b) {
        return a * b;
    }

    /** Returns {@code min(a + b, 255)}. */
    public static @Unsigned byte saturatingAdd(@Unsigned byte a, @Unsigned byte b) {
        return willAddOverflow(a, b) ? -1 : wrappingAdd(a, b);
    }

    /** Returns {@code min(a + b, 65535)}. */
    public static @Unsigned short saturatingAdd(@Unsigned short a, @Unsigned short b) {
        return willAddOverflow(a, b) ? -1 : wrappingAdd(a, b);
    }

    /** Returns {@code min(a + b, 2^32 - 1)}. */
    public static @Unsigned int saturatingAdd(@Unsigned int a, @Unsigned int b) {
        return willAddOverflow(a, b) ? -1 : wrappingAdd(a, b);
    }

    /** Returns {@code min(a + b, 2^64 - 1)}. */
    public static @Unsigned long saturatingAdd(@Unsigned long a, @Unsigned long b) {
        return willAddOverflow(a, b) ? -1L : wrappingAdd(a, b);
    }

    /** Adds a signed offset to unsigned {@code a}, clamping to {@code [0, 255]}. */
    public static @Unsigned byte saturatingAddSigned(@Unsigned byte a, int delta) {
        return (byte) Math.min(0xFFL, Math.max(0L, toUnsignedLong(a) + delta));
    }

    /** Adds a signed offset to unsigned {@code a}, clamping to {@code [0, 65535]}. */
    public static @Unsigned short saturatingAddSigned(@Unsigned short a, int delta) {
        return (short) Math.min(0xFFFFL, Math.max(0L, toUnsignedLong(a) + delta));
    }

    /** Adds a signed offset to unsigned {@code a}, clamping to {@code [0, 2^32 - 1]}. */
    public static @Unsigned int saturatingAddSigned(@Unsigned int a, int delta) {
        return (int) Math.min(0xFFFF_FFFFL, Math.max(0L, toUnsignedLong(a) + delta));
    }

    /** Adds a signed offset to unsigned {@code a}, clamping to {@code [0, 2^64 - 1]}. */
    public static @Unsigned long saturatingAddSigned(@Unsigned long a, long delta) {
        // Negating Long.MIN_VALUE gives the unsigned magnitude 2^63 in raw bits.
        return delta < 0L ? saturatingSub(a, -delta) : saturatingAdd(a, delta);
    }

    /** Returns {@code max(a - b, 0)}. */
    public static @Unsigned byte saturatingSub(@Unsigned byte a, @Unsigned byte b) {
        return willSubUnderflow(a, b) ? 0 : wrappingSub(a, b);
    }

    /** Returns {@code max(a - b, 0)}. */
    public static @Unsigned short saturatingSub(@Unsigned short a, @Unsigned short b) {
        return willSubUnderflow(a, b) ? 0 : wrappingSub(a, b);
    }

    /** Returns {@code max(a - b, 0)}. */
    public static @Unsigned int saturatingSub(@Unsigned int a, @Unsigned int b) {
        return willSubUnderflow(a, b) ? 0 : wrappingSub(a, b);
    }

    /** Returns {@code max(a - b, 0)}. */
    public static @Unsigned long saturatingSub(@Unsigned long a, @Unsigned long b) {
        return willSubUnderflow(a, b) ? 0L : wrappingSub(a, b);
    }

    /** Returns {@code min(a * b, 255)}. */
    public static @Unsigned byte saturatingMul(@Unsigned byte a, @Unsigned byte b) {
        return willMulOverflow(a, b) ? -1 : wrappingMul(a, b);
    }

    /** Returns {@code min(a * b, 65535)}. */
    public static @Unsigned short saturatingMul(@Unsigned short a, @Unsigned short b) {
        return willMulOverflow(a, b) ? -1 : wrappingMul(a, b);
    }

    /** Returns {@code min(a * b, 2^32 - 1)}. */
    public static @Unsigned int saturatingMul(@Unsigned int a, @Unsigned int b) {
        return willMulOverflow(a, b) ? -1 : wrappingMul(a, b);
    }

    /** Returns {@code min(a * b, 2^64 - 1)}. */
    public static @Unsigned long saturatingMul(@Unsigned long a, @Unsigned long b) {
        return willMulOverflow(a, b) ? -1L : wrappingMul(a, b);
    }

    /** Returns {@code a + b}, throwing {@link ArithmeticException} on u8 overflow. */
    public static @Unsigned byte strictAdd(@Unsigned byte a, @Unsigned byte b) {
        if (willAddOverflow(a, b)) {
            throw new ArithmeticException("u8 add overflow");
        }
        return wrappingAdd(a, b);
    }

    /** Returns {@code a + b}, throwing {@link ArithmeticException} on u16 overflow. */
    public static @Unsigned short strictAdd(@Unsigned short a, @Unsigned short b) {
        if (willAddOverflow(a, b)) {
            throw new ArithmeticException("u16 add overflow");
        }
        return wrappingAdd(a, b);
    }

    /** Returns {@code a + b}, throwing {@link ArithmeticException} on u32 overflow. */
    public static @Unsigned int strictAdd(@Unsigned int a, @Unsigned int b) {
        if (willAddOverflow(a, b)) {
            throw new ArithmeticException("u32 add overflow");
        }
        return wrappingAdd(a, b);
    }

    /** Returns {@code a + b}, throwing {@link ArithmeticException} on u64 overflow. */
    public static @Unsigned long strictAdd(@Unsigned long a, @Unsigned long b) {
        if (willAddOverflow(a, b)) {
            throw new ArithmeticException("u64 add overflow");
        }
        return wrappingAdd(a, b);
    }

    /** Returns {@code a - b}, throwing {@link ArithmeticException} on u8 underflow. */
    public static @Unsigned byte strictSub(@Unsigned byte a, @Unsigned byte b) {
        if (willSubUnderflow(a, b)) {
            throw new ArithmeticException("u8 sub underflow");
        }
        return wrappingSub(a, b);
    }

    /** Returns {@code a - b}, throwing {@link ArithmeticException} on u16 underflow. */
    public static @Unsigned short strictSub(@Unsigned short a, @Unsigned short b) {
        if (willSubUnderflow(a, b)) {
            throw new ArithmeticException("u16 sub underflow");
        }
        return wrappingSub(a, b);
    }

    /** Returns {@code a - b}, throwing {@link ArithmeticException} on u32 underflow. */
    public static @Unsigned int strictSub(@Unsigned int a, @Unsigned int b) {
        if (willSubUnderflow(a, b)) {
            throw new ArithmeticException("u32 sub underflow");
        }
        return wrappingSub(a, b);
    }

    /** Returns {@code a - b}, throwing {@link ArithmeticException} on u64 underflow. */
    public static @Unsigned long strictSub(@Unsigned long a, @Unsigned long b) {
        if (willSubUnderflow(a, b)) {
            throw new ArithmeticException("u64 sub underflow");
        }
        return wrappingSub(a, b);
    }

    /** Returns {@code a * b}, throwing {@link ArithmeticException} on u8 overflow. */
    public static @Unsigned byte strictMul(@Unsigned byte a, @Unsigned byte b) {
        if (willMulOverflow(a, b)) {
            throw new ArithmeticException("u8 mul overflow");
        }
        return wrappingMul(a, b);
    }

    /** Returns {@code a * b}, throwing {@link ArithmeticException} on u16 overflow. */
    public static @Unsigned short strictMul(@Unsigned short a, @Unsigned short b) {
        if (willMulOverflow(a, b)) {
            throw new ArithmeticException("u16 mul overflow");
        }
        return wrappingMul(a, b);
    }

    /** Returns {@code a * b}, throwing {@link ArithmeticException} on u32 overflow. */
    public static @Unsigned int strictMul(@Unsigned int a, @Unsigned int b) {
        if (willMulOverflow(a, b)) {
            throw new ArithmeticException("u32 mul overflow");
        }
        return wrappingMul(a, b);
    }

    /** Returns {@code a * b}, throwing {@link ArithmeticException} on u64 overflow. */
    public static @Unsigned long strictMul(@Unsigned long a, @Unsigned long b) {
        if (willMulOverflow(a, b)) {
            throw new ArithmeticException("u64 mul overflow");
        }
        return wrappingMul(a, b);
    }

    /** Returns {@code a + b} in {@code [0, 255]}, or {@code -1} on overflow. */
    public static int checkedAdd(@Unsigned byte a, @Unsigned byte b) {
        int s = (a & 0xFF) + (b & 0xFF);
        return s > 0xFF ? -1 : s;
    }

    /** Returns {@code a + b} in {@code [0, 65535]}, or {@code -1} on overflow. */
    public static int checkedAdd(@Unsigned short a, @Unsigned short b) {
        int s = (a & 0xFFFF) + (b & 0xFFFF);
        return s > 0xFFFF ? -1 : s;
    }

    /** Returns {@code a + b} in {@code [0, 0xFFFF_FFFFL]}, or {@code -1L} on overflow. */
    public static long checkedAdd(@Unsigned int a, @Unsigned int b) {
        long s = (a & 0xFFFF_FFFFL) + (b & 0xFFFF_FFFFL);
        return s > 0xFFFF_FFFFL ? -1L : s;
    }

    /** Returns {@code a - b} in {@code [0, 255]}, or {@code -1} on underflow. */
    public static int checkedSub(@Unsigned byte a, @Unsigned byte b) {
        int d = (a & 0xFF) - (b & 0xFF);
        return d < 0 ? -1 : d;
    }

    /** Returns {@code a - b} in {@code [0, 65535]}, or {@code -1} on underflow. */
    public static int checkedSub(@Unsigned short a, @Unsigned short b) {
        int d = (a & 0xFFFF) - (b & 0xFFFF);
        return d < 0 ? -1 : d;
    }

    /** Returns {@code a - b} in {@code [0, 0xFFFF_FFFFL]}, or {@code -1L} on underflow. */
    public static long checkedSub(@Unsigned int a, @Unsigned int b) {
        long d = (a & 0xFFFF_FFFFL) - (b & 0xFFFF_FFFFL);
        return d < 0L ? -1L : d;
    }

    /** Returns {@code a * b} in {@code [0, 255]}, or {@code -1} on overflow. */
    public static int checkedMul(@Unsigned byte a, @Unsigned byte b) {
        int p = (a & 0xFF) * (b & 0xFF);
        return p > 0xFF ? -1 : p;
    }

    /** Returns {@code a * b} in {@code [0, 65535]}, or {@code -1} on overflow. */
    public static int checkedMul(@Unsigned short a, @Unsigned short b) {
        int product = wideningMul(a, b);
        return (product >>> 16) != 0 ? -1 : product;
    }

    /** Returns {@code a * b} in {@code [0, 0xFFFF_FFFFL]}, or {@code -1L} on overflow. */
    public static long checkedMul(@Unsigned int a, @Unsigned int b) {
        long p = wideningMul(a, b);
        return (p >>> 32) != 0L ? -1L : p;
    }

    /** Returns {@code true} if unsigned {@code byte} addition {@code a + b} overflows. */
    public static boolean willAddOverflow(@Unsigned byte a, @Unsigned byte b) {
        return (a & 0xFF) + (b & 0xFF) > 0xFF;
    }

    /** Returns {@code true} if unsigned {@code short} addition {@code a + b} overflows. */
    public static boolean willAddOverflow(@Unsigned short a, @Unsigned short b) {
        return (a & 0xFFFF) + (b & 0xFFFF) > 0xFFFF;
    }

    /** Returns {@code true} if unsigned {@code int} addition {@code a + b} overflows. */
    public static boolean willAddOverflow(@Unsigned int a, @Unsigned int b) {
        return lt(a + b, a);
    }

    /** Returns {@code true} if unsigned {@code long} addition {@code a + b} overflows. */
    public static boolean willAddOverflow(@Unsigned long a, @Unsigned long b) {
        return lt(a + b, a);
    }

    /** Returns {@code true} if unsigned {@code byte} subtraction {@code a - b} underflows. */
    public static boolean willSubUnderflow(@Unsigned byte a, @Unsigned byte b) {
        return lt(a, b);
    }

    /** Returns {@code true} if unsigned {@code short} subtraction {@code a - b} underflows. */
    public static boolean willSubUnderflow(@Unsigned short a, @Unsigned short b) {
        return lt(a, b);
    }

    /** Returns {@code true} if unsigned {@code int} subtraction {@code a - b} underflows. */
    public static boolean willSubUnderflow(@Unsigned int a, @Unsigned int b) {
        return lt(a, b);
    }

    /** Returns {@code true} if unsigned {@code long} subtraction {@code a - b} underflows. */
    public static boolean willSubUnderflow(@Unsigned long a, @Unsigned long b) {
        return lt(a, b);
    }

    /** Returns {@code true} if unsigned {@code byte} multiplication {@code a * b} overflows. */
    public static boolean willMulOverflow(@Unsigned byte a, @Unsigned byte b) {
        return (a & 0xFF) * (b & 0xFF) > 0xFF;
    }

    /** Returns {@code true} if unsigned {@code short} multiplication {@code a * b} overflows. */
    public static boolean willMulOverflow(@Unsigned short a, @Unsigned short b) {
        return (wideningMul(a, b) >>> 16) != 0;
    }

    /** Returns {@code true} if unsigned {@code int} multiplication {@code a * b} overflows. */
    public static boolean willMulOverflow(@Unsigned int a, @Unsigned int b) {
        return mulHigh(a, b) != 0;
    }

    /** Returns {@code true} if unsigned {@code long} multiplication {@code a * b} overflows. */
    public static boolean willMulOverflow(@Unsigned long a, @Unsigned long b) {
        return mulHigh(a, b) != 0L;
    }

    /** Returns the full 16-bit unsigned product of two unsigned bytes (raw bits). */
    public static @Unsigned short wideningMul(@Unsigned byte a, @Unsigned byte b) {
        return (short) ((a & 0xFF) * (b & 0xFF));
    }

    /** Returns the full 32-bit unsigned product of two unsigned shorts (raw bits). */
    public static @Unsigned int wideningMul(@Unsigned short a, @Unsigned short b) {
        return (a & 0xFFFF) * (b & 0xFFFF);
    }

    /** Returns the full 64-bit unsigned product of two unsigned ints (raw bits). */
    public static @Unsigned long wideningMul(@Unsigned int a, @Unsigned int b) {
        return (a & 0xFFFF_FFFFL) * (b & 0xFFFF_FFFFL);
    }

    /** Returns the full 128-bit unsigned product of two unsigned longs. */
    public static U128 wideningMul(@Unsigned long a, @Unsigned long b) {
        return U128.fromBits(mulHigh(a, b), a * b);
    }

    /** Returns the high 32 bits of the unsigned 64-bit product {@code a * b}. */
    public static @Unsigned int mulHigh(@Unsigned int a, @Unsigned int b) {
        return (int) (wideningMul(a, b) >>> 32);
    }

    /** Returns the high 64 bits of the unsigned 128-bit product {@code a * b}. */
    public static @Unsigned long mulHigh(@Unsigned long a, @Unsigned long b) {
        return UnsignedLongMath.multiplyHigh(a, b);
    }

    /** Compares two {@code byte} values as unsigned. */
    public static int compare(@Unsigned byte a, @Unsigned byte b) {
        return Integer.compare(a & 0xFF, b & 0xFF);
    }

    /** Compares two {@code short} values as unsigned. */
    public static int compare(@Unsigned short a, @Unsigned short b) {
        return Integer.compare(a & 0xFFFF, b & 0xFFFF);
    }

    /** Compares two {@code int} values as unsigned. */
    public static int compare(@Unsigned int a, @Unsigned int b) {
        return Integer.compareUnsigned(a, b);
    }

    /** Compares two {@code long} values as unsigned. */
    public static int compare(@Unsigned long a, @Unsigned long b) {
        return Long.compareUnsigned(a, b);
    }

    /** Returns {@code true} if unsigned {@code a < b}. */
    public static boolean lt(@Unsigned byte a, @Unsigned byte b) {
        return (a & 0xFF) < (b & 0xFF);
    }

    /** Returns {@code true} if unsigned {@code a < b}. */
    public static boolean lt(@Unsigned short a, @Unsigned short b) {
        return (a & 0xFFFF) < (b & 0xFFFF);
    }

    /** Returns {@code true} if unsigned {@code a < b}. */
    public static boolean lt(@Unsigned int a, @Unsigned int b) {
        return compare(a, b) < 0;
    }

    /** Returns {@code true} if unsigned {@code a < b}. */
    public static boolean lt(@Unsigned long a, @Unsigned long b) {
        return compare(a, b) < 0;
    }

    /** Returns {@code true} if unsigned {@code a <= b}. */
    public static boolean le(@Unsigned byte a, @Unsigned byte b) {
        return (a & 0xFF) <= (b & 0xFF);
    }

    /** Returns {@code true} if unsigned {@code a <= b}. */
    public static boolean le(@Unsigned short a, @Unsigned short b) {
        return (a & 0xFFFF) <= (b & 0xFFFF);
    }

    /** Returns {@code true} if unsigned {@code a <= b}. */
    public static boolean le(@Unsigned int a, @Unsigned int b) {
        return compare(a, b) <= 0;
    }

    /** Returns {@code true} if unsigned {@code a <= b}. */
    public static boolean le(@Unsigned long a, @Unsigned long b) {
        return compare(a, b) <= 0;
    }

    /** Returns {@code true} if unsigned {@code a > b}. */
    public static boolean gt(@Unsigned byte a, @Unsigned byte b) {
        return (a & 0xFF) > (b & 0xFF);
    }

    /** Returns {@code true} if unsigned {@code a > b}. */
    public static boolean gt(@Unsigned short a, @Unsigned short b) {
        return (a & 0xFFFF) > (b & 0xFFFF);
    }

    /** Returns {@code true} if unsigned {@code a > b}. */
    public static boolean gt(@Unsigned int a, @Unsigned int b) {
        return compare(a, b) > 0;
    }

    /** Returns {@code true} if unsigned {@code a > b}. */
    public static boolean gt(@Unsigned long a, @Unsigned long b) {
        return compare(a, b) > 0;
    }

    /** Returns {@code true} if unsigned {@code a >= b}. */
    public static boolean ge(@Unsigned byte a, @Unsigned byte b) {
        return (a & 0xFF) >= (b & 0xFF);
    }

    /** Returns {@code true} if unsigned {@code a >= b}. */
    public static boolean ge(@Unsigned short a, @Unsigned short b) {
        return (a & 0xFFFF) >= (b & 0xFFFF);
    }

    /** Returns {@code true} if unsigned {@code a >= b}. */
    public static boolean ge(@Unsigned int a, @Unsigned int b) {
        return compare(a, b) >= 0;
    }

    /** Returns {@code true} if unsigned {@code a >= b}. */
    public static boolean ge(@Unsigned long a, @Unsigned long b) {
        return compare(a, b) >= 0;
    }

    /** Returns the unsigned minimum of {@code a} and {@code b}. */
    public static @Unsigned byte min(@Unsigned byte a, @Unsigned byte b) {
        return le(a, b) ? a : b;
    }

    /** Returns the unsigned minimum of {@code a} and {@code b}. */
    public static @Unsigned short min(@Unsigned short a, @Unsigned short b) {
        return le(a, b) ? a : b;
    }

    /** Returns the unsigned minimum of {@code a} and {@code b}. */
    public static @Unsigned int min(@Unsigned int a, @Unsigned int b) {
        return le(a, b) ? a : b;
    }

    /** Returns the unsigned minimum of {@code a} and {@code b}. */
    public static @Unsigned long min(@Unsigned long a, @Unsigned long b) {
        return le(a, b) ? a : b;
    }

    /** Returns the unsigned maximum of {@code a} and {@code b}. */
    public static @Unsigned byte max(@Unsigned byte a, @Unsigned byte b) {
        return ge(a, b) ? a : b;
    }

    /** Returns the unsigned maximum of {@code a} and {@code b}. */
    public static @Unsigned short max(@Unsigned short a, @Unsigned short b) {
        return ge(a, b) ? a : b;
    }

    /** Returns the unsigned maximum of {@code a} and {@code b}. */
    public static @Unsigned int max(@Unsigned int a, @Unsigned int b) {
        return ge(a, b) ? a : b;
    }

    /** Returns the unsigned maximum of {@code a} and {@code b}. */
    public static @Unsigned long max(@Unsigned long a, @Unsigned long b) {
        return ge(a, b) ? a : b;
    }

    /** Clamps unsigned {@code value} into {@code [min, max]}. */
    public static @Unsigned byte clamp(@Unsigned byte value, @Unsigned byte min, @Unsigned byte max) {
        if (gt(min, max)) {
            throw new IllegalArgumentException("min (" + toUnsignedInt(min) + ") > max (" + toUnsignedInt(max) + ")");
        }
        return lt(value, min) ? min : (gt(value, max) ? max : value);
    }

    /** Clamps unsigned {@code value} into {@code [min, max]}. */
    public static @Unsigned short clamp(@Unsigned short value, @Unsigned short min, @Unsigned short max) {
        if (gt(min, max)) {
            throw new IllegalArgumentException("min (" + toUnsignedInt(min) + ") > max (" + toUnsignedInt(max) + ")");
        }
        return lt(value, min) ? min : (gt(value, max) ? max : value);
    }

    /** Clamps unsigned {@code value} into {@code [min, max]}. */
    public static @Unsigned int clamp(@Unsigned int value, @Unsigned int min, @Unsigned int max) {
        if (gt(min, max)) {
            throw new IllegalArgumentException(
                    "min (" + toUnsignedString(min) + ") > max (" + toUnsignedString(max) + ")");
        }
        return lt(value, min) ? min : (gt(value, max) ? max : value);
    }

    /** Clamps unsigned {@code value} into {@code [min, max]}. */
    public static @Unsigned long clamp(@Unsigned long value, @Unsigned long min, @Unsigned long max) {
        if (gt(min, max)) {
            throw new IllegalArgumentException(
                    "min (" + toUnsignedString(min) + ") > max (" + toUnsignedString(max) + ")");
        }
        return lt(value, min) ? min : (gt(value, max) ? max : value);
    }

    /** Returns {@code |a - b|} for unsigned bytes without overflow. */
    public static @Unsigned byte absDiff(@Unsigned byte a, @Unsigned byte b) {
        return (byte) Math.abs(toUnsignedInt(a) - toUnsignedInt(b));
    }

    /** Returns {@code |a - b|} for unsigned shorts without overflow. */
    public static @Unsigned short absDiff(@Unsigned short a, @Unsigned short b) {
        return (short) Math.abs(toUnsignedInt(a) - toUnsignedInt(b));
    }

    /** Returns {@code |a - b|} for unsigned ints without overflow. */
    public static @Unsigned int absDiff(@Unsigned int a, @Unsigned int b) {
        return gt(a, b) ? a - b : b - a;
    }

    /** Returns {@code |a - b|} for unsigned longs without overflow. */
    public static @Unsigned long absDiff(@Unsigned long a, @Unsigned long b) {
        return gt(a, b) ? a - b : b - a;
    }

    /** Returns {@code floor((a + b) / 2)} for unsigned bytes without overflow. */
    public static @Unsigned byte midpoint(@Unsigned byte a, @Unsigned byte b) {
        return (byte) (((a & 0xFF) + (b & 0xFF)) >>> 1);
    }

    /** Returns {@code floor((a + b) / 2)} for unsigned shorts without overflow. */
    public static @Unsigned short midpoint(@Unsigned short a, @Unsigned short b) {
        return (short) (((a & 0xFFFF) + (b & 0xFFFF)) >>> 1);
    }

    /** Returns {@code floor((a + b) / 2)} for unsigned ints without overflow. */
    public static @Unsigned int midpoint(@Unsigned int a, @Unsigned int b) {
        return ((a ^ b) >>> 1) + (a & b);
    }

    /** Returns {@code floor((a + b) / 2)} for unsigned longs without overflow. */
    public static @Unsigned long midpoint(@Unsigned long a, @Unsigned long b) {
        return ((a ^ b) >>> 1) + (a & b);
    }

    /** Returns the integer square root of unsigned {@code x}, rounded down. */
    public static @Unsigned byte isqrt(@Unsigned byte x) {
        return (byte) Math.sqrt(toUnsignedDouble(x));
    }

    /** Returns the integer square root of unsigned {@code x}, rounded down. */
    public static @Unsigned short isqrt(@Unsigned short x) {
        return (short) Math.sqrt(toUnsignedDouble(x));
    }

    /** Returns the integer square root of unsigned {@code x}, rounded down. */
    public static @Unsigned int isqrt(@Unsigned int x) {
        return (int) Math.sqrt(toUnsignedDouble(x));
    }

    /** Returns the integer square root of unsigned {@code x}, rounded down. */
    public static @Unsigned long isqrt(@Unsigned long x) {
        long root = (long) Math.sqrt(toUnsignedDouble(x));
        // Rounding can lift a value just below a square to the next root.
        // Only the estimate 2^32 has a square that does not fit in an unsigned long.
        return root == (1L << 32) || gt(root * root, x) ? root - 1L : root;
    }

    /** Returns {@code floor(log2(x))}, throwing {@link ArithmeticException} for zero. */
    public static int ilog2(@Unsigned byte x) {
        return ilog2(toUnsignedInt(x));
    }

    /** Returns {@code floor(log2(x))}, throwing {@link ArithmeticException} for zero. */
    public static int ilog2(@Unsigned short x) {
        return ilog2(toUnsignedInt(x));
    }

    /** Returns {@code floor(log2(x))}, throwing {@link ArithmeticException} for zero. */
    public static int ilog2(@Unsigned int x) {
        if (x == 0) {
            throw new ArithmeticException("Logarithm of zero");
        }
        return Integer.SIZE - 1 - leadingZeros(x);
    }

    /** Returns {@code floor(log2(x))}, throwing {@link ArithmeticException} for zero. */
    public static int ilog2(@Unsigned long x) {
        if (x == 0L) {
            throw new ArithmeticException("Logarithm of zero");
        }
        return Long.SIZE - 1 - leadingZeros(x);
    }

    /** Returns {@code floor(log10(x))}, throwing {@link ArithmeticException} for zero. */
    public static int ilog10(@Unsigned byte x) {
        return ilog10(toUnsignedLong(x));
    }

    /** Returns {@code floor(log10(x))}, throwing {@link ArithmeticException} for zero. */
    public static int ilog10(@Unsigned short x) {
        return ilog10(toUnsignedLong(x));
    }

    /** Returns {@code floor(log10(x))}, throwing {@link ArithmeticException} for zero. */
    public static int ilog10(@Unsigned int x) {
        return ilog10(toUnsignedLong(x));
    }

    /** Returns {@code floor(log10(x))}, throwing {@link ArithmeticException} for zero. */
    public static int ilog10(@Unsigned long x) {
        if (x == 0L) {
            throw new ArithmeticException("Logarithm of zero");
        }
        return decimalLength(x) - 1;
    }

    /** Returns unsigned quotient {@code floor(a / b)}. */
    public static @Unsigned byte div(@Unsigned byte a, @Unsigned byte b) {
        return (byte) ((a & 0xFF) / (b & 0xFF));
    }

    /** Returns unsigned quotient {@code floor(a / b)}. */
    public static @Unsigned short div(@Unsigned short a, @Unsigned short b) {
        return (short) ((a & 0xFFFF) / (b & 0xFFFF));
    }

    /** Returns unsigned quotient {@code floor(a / b)}. */
    public static @Unsigned int div(@Unsigned int a, @Unsigned int b) {
        return Integer.divideUnsigned(a, b);
    }

    /** Returns unsigned quotient {@code floor(a / b)}. */
    public static @Unsigned long div(@Unsigned long a, @Unsigned long b) {
        return UnsignedLongMath.divide(a, b);
    }

    /** Returns unsigned remainder {@code a mod b}. */
    public static @Unsigned byte rem(@Unsigned byte a, @Unsigned byte b) {
        return (byte) ((a & 0xFF) % (b & 0xFF));
    }

    /** Returns unsigned remainder {@code a mod b}. */
    public static @Unsigned short rem(@Unsigned short a, @Unsigned short b) {
        return (short) ((a & 0xFFFF) % (b & 0xFFFF));
    }

    /** Returns unsigned remainder {@code a mod b}. */
    public static @Unsigned int rem(@Unsigned int a, @Unsigned int b) {
        return Integer.remainderUnsigned(a, b);
    }

    /** Returns unsigned remainder {@code a mod b}. */
    public static @Unsigned long rem(@Unsigned long a, @Unsigned long b) {
        return UnsignedLongMath.remainder(a, b);
    }

    /** Returns {@code ceil(a / b)} for unsigned bytes without overflow. */
    public static @Unsigned byte divCeil(@Unsigned byte a, @Unsigned byte b) {
        int dividend = toUnsignedInt(a);
        int divisor = toUnsignedInt(b);
        return (byte) ((dividend + divisor - 1) / divisor);
    }

    /** Returns {@code ceil(a / b)} for unsigned shorts without overflow. */
    public static @Unsigned short divCeil(@Unsigned short a, @Unsigned short b) {
        int dividend = toUnsignedInt(a);
        int divisor = toUnsignedInt(b);
        return (short) ((dividend + divisor - 1) / divisor);
    }

    /** Returns {@code ceil(a / b)} for unsigned ints without overflow. */
    public static @Unsigned int divCeil(@Unsigned int a, @Unsigned int b) {
        int quotient = div(a, b);
        return quotient * b == a ? quotient : quotient + 1;
    }

    /** Returns {@code ceil(a / b)} for unsigned longs without overflow. */
    public static @Unsigned long divCeil(@Unsigned long a, @Unsigned long b) {
        long quotient = div(a, b);
        return quotient * b == a ? quotient : quotient + 1L;
    }

    /** Tests whether {@code value} is a multiple of {@code divisor}. Only zero is a multiple of zero. */
    public static boolean isMultipleOf(@Unsigned byte value, @Unsigned byte divisor) {
        return divisor == 0 ? value == 0 : rem(value, divisor) == 0;
    }

    /** Tests whether {@code value} is a multiple of {@code divisor}. Only zero is a multiple of zero. */
    public static boolean isMultipleOf(@Unsigned short value, @Unsigned short divisor) {
        return divisor == 0 ? value == 0 : rem(value, divisor) == 0;
    }

    /** Tests whether {@code value} is a multiple of {@code divisor}. Only zero is a multiple of zero. */
    public static boolean isMultipleOf(@Unsigned int value, @Unsigned int divisor) {
        return divisor == 0 ? value == 0 : rem(value, divisor) == 0;
    }

    /** Tests whether {@code value} is a multiple of {@code divisor}. Only zero is a multiple of zero. */
    public static boolean isMultipleOf(@Unsigned long value, @Unsigned long divisor) {
        return divisor == 0L ? value == 0L : rem(value, divisor) == 0L;
    }

    /**
     * Rounds unsigned {@code value} up to a multiple of {@code multiple}.
     *
     * @throws ArithmeticException if {@code multiple == 0} or the result overflows {@code u8}
     */
    public static @Unsigned byte nextMultipleOf(@Unsigned byte value, @Unsigned byte multiple) {
        byte remainder = rem(value, multiple);
        return remainder == 0 ? value : strictAdd(value, wrappingSub(multiple, remainder));
    }

    /**
     * Rounds unsigned {@code value} up to a multiple of {@code multiple}.
     *
     * @throws ArithmeticException if {@code multiple == 0} or the result overflows {@code u16}
     */
    public static @Unsigned short nextMultipleOf(@Unsigned short value, @Unsigned short multiple) {
        short remainder = rem(value, multiple);
        return remainder == 0 ? value : strictAdd(value, wrappingSub(multiple, remainder));
    }

    /**
     * Rounds unsigned {@code value} up to a multiple of {@code multiple}.
     *
     * @throws ArithmeticException if {@code multiple == 0} or the result overflows {@code u32}
     */
    public static @Unsigned int nextMultipleOf(@Unsigned int value, @Unsigned int multiple) {
        int remainder = rem(value, multiple);
        return remainder == 0 ? value : strictAdd(value, wrappingSub(multiple, remainder));
    }

    /**
     * Rounds unsigned {@code value} up to a multiple of {@code multiple}.
     *
     * @throws ArithmeticException if {@code multiple == 0} or the result overflows {@code u64}
     */
    public static @Unsigned long nextMultipleOf(@Unsigned long value, @Unsigned long multiple) {
        long remainder = rem(value, multiple);
        return remainder == 0L ? value : strictAdd(value, wrappingSub(multiple, remainder));
    }

    /** Returns {@code true} if unsigned {@code x} is a power of two. */
    public static boolean isPowerOfTwo(@Unsigned byte x) {
        return isPowerOfTwo(toUnsignedInt(x));
    }

    /** Returns {@code true} if unsigned {@code x} is a power of two. */
    public static boolean isPowerOfTwo(@Unsigned short x) {
        return isPowerOfTwo(toUnsignedInt(x));
    }

    /** Returns {@code true} if unsigned {@code x} is a power of two. */
    public static boolean isPowerOfTwo(@Unsigned int x) {
        return x != 0 && (x & (x - 1)) == 0;
    }

    /** Returns {@code true} if unsigned {@code x} is a power of two. */
    public static boolean isPowerOfTwo(@Unsigned long x) {
        return x != 0L && (x & (x - 1L)) == 0L;
    }

    /**
     * Returns the smallest power of two greater than or equal to unsigned {@code x} ({@code 0 -> 1}).
     *
     * @throws ArithmeticException if {@code x > 128}
     */
    public static @Unsigned byte nextPowerOfTwo(@Unsigned byte x) {
        int power = nextPowerOfTwo(toUnsignedInt(x));
        if (power > 0xFF) {
            throw new ArithmeticException("u8 nextPowerOfTwo overflow");
        }
        return (byte) power;
    }

    /**
     * Returns the smallest power of two greater than or equal to unsigned {@code x} ({@code 0 -> 1}).
     *
     * @throws ArithmeticException if {@code x > 32768}
     */
    public static @Unsigned short nextPowerOfTwo(@Unsigned short x) {
        int power = nextPowerOfTwo(toUnsignedInt(x));
        if (power > 0xFFFF) {
            throw new ArithmeticException("u16 nextPowerOfTwo overflow");
        }
        return (short) power;
    }

    /**
     * Returns the smallest power of two greater than or equal to unsigned {@code x} ({@code 0 -> 1}).
     *
     * @throws ArithmeticException if {@code x > 2^31}
     */
    public static @Unsigned int nextPowerOfTwo(@Unsigned int x) {
        if (x == 0 || x == 1) {
            return 1;
        }
        int lz = Integer.numberOfLeadingZeros(x - 1);
        if (lz == 0) {
            throw new ArithmeticException("u32 nextPowerOfTwo overflow");
        }
        return 1 << (32 - lz);
    }

    /**
     * Returns the smallest power of two greater than or equal to unsigned {@code x} ({@code 0 -> 1}).
     *
     * @throws ArithmeticException if {@code x > 2^63}
     */
    public static @Unsigned long nextPowerOfTwo(@Unsigned long x) {
        if (x == 0L || x == 1L) {
            return 1L;
        }
        int lz = Long.numberOfLeadingZeros(x - 1L);
        if (lz == 0) {
            throw new ArithmeticException("u64 nextPowerOfTwo overflow");
        }
        return 1L << (64 - lz);
    }

    /** Returns the number of leading zero bits in the 8-bit value {@code x}. */
    public static int leadingZeros(@Unsigned byte x) {
        return Integer.numberOfLeadingZeros(x & 0xFF) - 24;
    }

    /** Returns the number of leading zero bits in the 16-bit value {@code x}. */
    public static int leadingZeros(@Unsigned short x) {
        return Integer.numberOfLeadingZeros(x & 0xFFFF) - 16;
    }

    /** Returns the number of leading zero bits in {@code x}. */
    public static int leadingZeros(@Unsigned int x) {
        return Integer.numberOfLeadingZeros(x);
    }

    /** Returns the number of leading zero bits in {@code x}. */
    public static int leadingZeros(@Unsigned long x) {
        return Long.numberOfLeadingZeros(x);
    }

    /** Returns the number of trailing zero bits in the 8-bit value {@code x} ({@code 8} for 0). */
    public static int trailingZeros(@Unsigned byte x) {
        return x == 0 ? 8 : Integer.numberOfTrailingZeros(x & 0xFF);
    }

    /** Returns the number of trailing zero bits in the 16-bit value {@code x} ({@code 16} for 0). */
    public static int trailingZeros(@Unsigned short x) {
        return x == 0 ? 16 : Integer.numberOfTrailingZeros(x & 0xFFFF);
    }

    /** Returns the number of trailing zero bits in {@code x} ({@code 32} for 0). */
    public static int trailingZeros(@Unsigned int x) {
        return Integer.numberOfTrailingZeros(x);
    }

    /** Returns the number of trailing zero bits in {@code x} ({@code 64} for 0). */
    public static int trailingZeros(@Unsigned long x) {
        return Long.numberOfTrailingZeros(x);
    }

    /** Returns the population count (number of set bits) of the 8-bit value {@code x}. */
    public static int countOnes(@Unsigned byte x) {
        return Integer.bitCount(x & 0xFF);
    }

    /** Returns the population count (number of set bits) of the 16-bit value {@code x}. */
    public static int countOnes(@Unsigned short x) {
        return Integer.bitCount(x & 0xFFFF);
    }

    /** Returns the population count (number of set bits) of {@code x}. */
    public static int countOnes(@Unsigned int x) {
        return Integer.bitCount(x);
    }

    /** Returns the population count (number of set bits) of {@code x}. */
    public static int countOnes(@Unsigned long x) {
        return Long.bitCount(x);
    }

    /** Rotates the 8-bit value {@code x} left by {@code distance & 7} bits. */
    public static @Unsigned byte rotateLeft(@Unsigned byte x, int distance) {
        int d = distance & 7;
        int v = x & 0xFF;
        return (byte) ((v << d) | (v >>> (8 - d)));
    }

    /** Rotates the 16-bit value {@code x} left by {@code distance & 15} bits. */
    public static @Unsigned short rotateLeft(@Unsigned short x, int distance) {
        int d = distance & 15;
        int v = x & 0xFFFF;
        return (short) ((v << d) | (v >>> (16 - d)));
    }

    /** Rotates {@code x} left by {@code distance} bits. */
    public static @Unsigned int rotateLeft(@Unsigned int x, int distance) {
        return Integer.rotateLeft(x, distance);
    }

    /** Rotates {@code x} left by {@code distance} bits. */
    public static @Unsigned long rotateLeft(@Unsigned long x, int distance) {
        return Long.rotateLeft(x, distance);
    }

    /** Rotates the 8-bit value {@code x} right by {@code distance & 7} bits. */
    public static @Unsigned byte rotateRight(@Unsigned byte x, int distance) {
        return rotateLeft(x, -distance);
    }

    /** Rotates the 16-bit value {@code x} right by {@code distance & 15} bits. */
    public static @Unsigned short rotateRight(@Unsigned short x, int distance) {
        return rotateLeft(x, -distance);
    }

    /** Rotates {@code x} right by {@code distance} bits. */
    public static @Unsigned int rotateRight(@Unsigned int x, int distance) {
        return Integer.rotateRight(x, distance);
    }

    /** Rotates {@code x} right by {@code distance} bits. */
    public static @Unsigned long rotateRight(@Unsigned long x, int distance) {
        return Long.rotateRight(x, distance);
    }

    /** Reverses byte order of {@code x} (identity for a single byte). */
    public static @Unsigned byte reverseBytes(@Unsigned byte x) {
        return x;
    }

    /** Reverses byte order of {@code x}. */
    public static @Unsigned short reverseBytes(@Unsigned short x) {
        return Short.reverseBytes(x);
    }

    /** Reverses byte order of {@code x}. */
    public static @Unsigned int reverseBytes(@Unsigned int x) {
        return Integer.reverseBytes(x);
    }

    /** Reverses byte order of {@code x}. */
    public static @Unsigned long reverseBytes(@Unsigned long x) {
        return Long.reverseBytes(x);
    }

    /** Reverses bit order of the 8-bit value {@code x}. */
    public static @Unsigned byte reverseBits(@Unsigned byte x) {
        return (byte) (Integer.reverse(x & 0xFF) >>> 24);
    }

    /** Reverses bit order of the 16-bit value {@code x}. */
    public static @Unsigned short reverseBits(@Unsigned short x) {
        return (short) (Integer.reverse(x & 0xFFFF) >>> 16);
    }

    /** Reverses bit order of {@code x}. */
    public static @Unsigned int reverseBits(@Unsigned int x) {
        return Integer.reverse(x);
    }

    /** Reverses bit order of {@code x}. */
    public static @Unsigned long reverseBits(@Unsigned long x) {
        return Long.reverse(x);
    }

    /** Zero-extends an unsigned {@code byte} to {@code int}. */
    public static int toUnsignedInt(@Unsigned byte x) {
        return x & 0xFF;
    }

    /** Zero-extends an unsigned {@code short} to {@code int}. */
    public static int toUnsignedInt(@Unsigned short x) {
        return x & 0xFFFF;
    }

    /** Zero-extends an unsigned {@code byte} to {@code long}. */
    public static long toUnsignedLong(@Unsigned byte x) {
        return x & 0xFFL;
    }

    /** Zero-extends an unsigned {@code short} to {@code long}. */
    public static long toUnsignedLong(@Unsigned short x) {
        return x & 0xFFFFL;
    }

    /** Zero-extends an unsigned {@code int} to {@code long}. */
    public static long toUnsignedLong(@Unsigned int x) {
        return x & 0xFFFF_FFFFL;
    }

    /** Converts an unsigned {@code byte} to {@code float}. */
    public static float toUnsignedFloat(@Unsigned byte x) {
        return (float) (x & 0xFF);
    }

    /** Converts an unsigned {@code short} to {@code float}. */
    public static float toUnsignedFloat(@Unsigned short x) {
        return (float) (x & 0xFFFF);
    }

    /** Converts an unsigned {@code int} to {@code float} with IEEE-754 round-to-nearest-even. */
    public static float toUnsignedFloat(@Unsigned int x) {
        return (float) (x & 0xFFFF_FFFFL);
    }

    /** Converts an unsigned {@code long} to {@code float} with IEEE-754 round-to-nearest-even. */
    public static float toUnsignedFloat(@Unsigned long x) {
        if (x >= 0L) {
            return (float) x;
        }
        return ((x >>> 1) | (x & 1L)) * 2.0f;
    }

    /** Converts an unsigned {@code byte} to {@code double}. */
    public static double toUnsignedDouble(@Unsigned byte x) {
        return (double) (x & 0xFF);
    }

    /** Converts an unsigned {@code short} to {@code double}. */
    public static double toUnsignedDouble(@Unsigned short x) {
        return (double) (x & 0xFFFF);
    }

    /** Converts an unsigned {@code int} to {@code double} losslessly. */
    public static double toUnsignedDouble(@Unsigned int x) {
        return (double) (x & 0xFFFF_FFFFL);
    }

    /** Converts an unsigned {@code long} to {@code double} with IEEE-754 round-to-nearest-even. */
    public static double toUnsignedDouble(@Unsigned long x) {
        if (x >= 0L) {
            return (double) x;
        }
        return ((x >>> 1) | (x & 1L)) * 2.0;
    }

    /** Reads a big-endian {@code u16} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned short readU16BE(byte[] buf, int off) {
        return UnsignedIntrinsics.readU16BE(buf, off);
    }

    /** Reads a little-endian {@code u16} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned short readU16LE(byte[] buf, int off) {
        return UnsignedIntrinsics.readU16LE(buf, off);
    }

    /** Reads a big-endian {@code u32} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned int readU32BE(byte[] buf, int off) {
        return UnsignedIntrinsics.readU32BE(buf, off);
    }

    /** Reads a little-endian {@code u32} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned int readU32LE(byte[] buf, int off) {
        return UnsignedIntrinsics.readU32LE(buf, off);
    }

    /** Reads a big-endian {@code u64} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned long readU64BE(byte[] buf, int off) {
        return UnsignedIntrinsics.readU64BE(buf, off);
    }

    /** Reads a little-endian {@code u64} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned long readU64LE(byte[] buf, int off) {
        return UnsignedIntrinsics.readU64LE(buf, off);
    }

    /** Writes a big-endian {@code u16} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU16BE(byte[] buf, int off, @Unsigned short bits) {
        UnsignedIntrinsics.writeU16BE(buf, off, bits);
    }

    /** Writes a little-endian {@code u16} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU16LE(byte[] buf, int off, @Unsigned short bits) {
        UnsignedIntrinsics.writeU16LE(buf, off, bits);
    }

    /** Writes a big-endian {@code u32} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU32BE(byte[] buf, int off, @Unsigned int bits) {
        UnsignedIntrinsics.writeU32BE(buf, off, bits);
    }

    /** Writes a little-endian {@code u32} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU32LE(byte[] buf, int off, @Unsigned int bits) {
        UnsignedIntrinsics.writeU32LE(buf, off, bits);
    }

    /** Writes a big-endian {@code u64} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU64BE(byte[] buf, int off, @Unsigned long bits) {
        UnsignedIntrinsics.writeU64BE(buf, off, bits);
    }

    /** Writes a little-endian {@code u64} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU64LE(byte[] buf, int off, @Unsigned long bits) {
        UnsignedIntrinsics.writeU64LE(buf, off, bits);
    }

    /** Reads a big-endian {@code u16} at absolute offset {@code off}. */
    public static @Unsigned short readU16BE(ByteBuffer buf, int off) {
        short v = buf.getShort(off);
        return buf.order() == ByteOrder.BIG_ENDIAN ? v : Short.reverseBytes(v);
    }

    /** Reads a little-endian {@code u16} at absolute offset {@code off}. */
    public static @Unsigned short readU16LE(ByteBuffer buf, int off) {
        short v = buf.getShort(off);
        return buf.order() == ByteOrder.LITTLE_ENDIAN ? v : Short.reverseBytes(v);
    }

    /** Reads a big-endian {@code u32} at absolute offset {@code off}. */
    public static @Unsigned int readU32BE(ByteBuffer buf, int off) {
        int v = buf.getInt(off);
        return buf.order() == ByteOrder.BIG_ENDIAN ? v : Integer.reverseBytes(v);
    }

    /** Reads a little-endian {@code u32} at absolute offset {@code off}. */
    public static @Unsigned int readU32LE(ByteBuffer buf, int off) {
        int v = buf.getInt(off);
        return buf.order() == ByteOrder.LITTLE_ENDIAN ? v : Integer.reverseBytes(v);
    }

    /** Reads a big-endian {@code u64} at absolute offset {@code off}. */
    public static @Unsigned long readU64BE(ByteBuffer buf, int off) {
        long v = buf.getLong(off);
        return buf.order() == ByteOrder.BIG_ENDIAN ? v : Long.reverseBytes(v);
    }

    /** Reads a little-endian {@code u64} at absolute offset {@code off}. */
    public static @Unsigned long readU64LE(ByteBuffer buf, int off) {
        long v = buf.getLong(off);
        return buf.order() == ByteOrder.LITTLE_ENDIAN ? v : Long.reverseBytes(v);
    }

    /** Writes a big-endian {@code u16} at absolute offset {@code off}. */
    public static void writeU16BE(ByteBuffer buf, int off, @Unsigned short bits) {
        buf.putShort(off, buf.order() == ByteOrder.BIG_ENDIAN ? bits : Short.reverseBytes(bits));
    }

    /** Writes a little-endian {@code u16} at absolute offset {@code off}. */
    public static void writeU16LE(ByteBuffer buf, int off, @Unsigned short bits) {
        buf.putShort(off, buf.order() == ByteOrder.LITTLE_ENDIAN ? bits : Short.reverseBytes(bits));
    }

    /** Writes a big-endian {@code u32} at absolute offset {@code off}. */
    public static void writeU32BE(ByteBuffer buf, int off, @Unsigned int bits) {
        buf.putInt(off, buf.order() == ByteOrder.BIG_ENDIAN ? bits : Integer.reverseBytes(bits));
    }

    /** Writes a little-endian {@code u32} at absolute offset {@code off}. */
    public static void writeU32LE(ByteBuffer buf, int off, @Unsigned int bits) {
        buf.putInt(off, buf.order() == ByteOrder.LITTLE_ENDIAN ? bits : Integer.reverseBytes(bits));
    }

    /** Writes a big-endian {@code u64} at absolute offset {@code off}. */
    public static void writeU64BE(ByteBuffer buf, int off, @Unsigned long bits) {
        buf.putLong(off, buf.order() == ByteOrder.BIG_ENDIAN ? bits : Long.reverseBytes(bits));
    }

    /** Writes a little-endian {@code u64} at absolute offset {@code off}. */
    public static void writeU64LE(ByteBuffer buf, int off, @Unsigned long bits) {
        buf.putLong(off, buf.order() == ByteOrder.LITTLE_ENDIAN ? bits : Long.reverseBytes(bits));
    }

    /** Parses a decimal unsigned 8-bit integer. */
    public static @Unsigned byte parseU8(CharSequence s) {
        return parseU8(s, 0, s.length(), 10);
    }

    /** Parses an unsigned 8-bit integer in {@code radix}. */
    public static @Unsigned byte parseU8(CharSequence s, int radix) {
        return parseU8(s, 0, s.length(), radix);
    }

    /** Parses an unsigned 8-bit integer from {@code s[begin..end)} in {@code radix}. */
    public static @Unsigned byte parseU8(CharSequence s, int begin, int end, int radix) {
        int value = parseU32(s, begin, end, radix);
        if ((value & ~0xFF) != 0) {
            throw new NumberFormatException("Value exceeds unsigned byte range");
        }
        return (byte) value;
    }

    /** Parses a decimal unsigned 16-bit integer. */
    public static @Unsigned short parseU16(CharSequence s) {
        return parseU16(s, 0, s.length(), 10);
    }

    /** Parses an unsigned 16-bit integer in {@code radix}. */
    public static @Unsigned short parseU16(CharSequence s, int radix) {
        return parseU16(s, 0, s.length(), radix);
    }

    /** Parses an unsigned 16-bit integer from {@code s[begin..end)} in {@code radix}. */
    public static @Unsigned short parseU16(CharSequence s, int begin, int end, int radix) {
        int value = parseU32(s, begin, end, radix);
        if ((value & ~0xFFFF) != 0) {
            throw new NumberFormatException("Value exceeds unsigned short range");
        }
        return (short) value;
    }

    /** Parses a decimal unsigned 32-bit integer. */
    public static @Unsigned int parseU32(CharSequence s) {
        return parseU32(s, 0, s.length(), 10);
    }

    /** Parses an unsigned 32-bit integer in {@code radix}. */
    public static @Unsigned int parseU32(CharSequence s, int radix) {
        return parseU32(s, 0, s.length(), radix);
    }

    /** Parses an unsigned 32-bit integer from {@code s[begin..end)} in {@code radix}. */
    public static @Unsigned int parseU32(CharSequence s, int begin, int end, int radix) {
        return UnsignedIntrinsics.parseUnsignedInt(s, begin, end, radix);
    }

    /** Parses a decimal unsigned 64-bit integer. */
    public static @Unsigned long parseU64(CharSequence s) {
        return parseU64(s, 0, s.length(), 10);
    }

    /** Parses an unsigned 64-bit integer in {@code radix}. */
    public static @Unsigned long parseU64(CharSequence s, int radix) {
        return parseU64(s, 0, s.length(), radix);
    }

    /** Parses an unsigned 64-bit integer from {@code s[begin..end)} in {@code radix}. */
    public static @Unsigned long parseU64(CharSequence s, int begin, int end, int radix) {
        return UnsignedIntrinsics.parseUnsignedLong(s, begin, end, radix);
    }

    /** Formats an unsigned {@code byte} as base-10 text. */
    public static String toUnsignedString(@Unsigned byte bits) {
        return Integer.toString(bits & 0xFF);
    }

    /** Formats an unsigned {@code byte} in {@code radix}. */
    public static String toUnsignedString(@Unsigned byte bits, int radix) {
        return Integer.toString(bits & 0xFF, radix);
    }

    /** Formats an unsigned {@code short} as base-10 text. */
    public static String toUnsignedString(@Unsigned short bits) {
        return Integer.toString(bits & 0xFFFF);
    }

    /** Formats an unsigned {@code short} in {@code radix}. */
    public static String toUnsignedString(@Unsigned short bits, int radix) {
        return Integer.toString(bits & 0xFFFF, radix);
    }

    /** Formats an unsigned {@code int} as base-10 text. */
    public static String toUnsignedString(@Unsigned int bits) {
        return Integer.toUnsignedString(bits);
    }

    /** Formats an unsigned {@code int} in {@code radix}. */
    public static String toUnsignedString(@Unsigned int bits, int radix) {
        return Integer.toUnsignedString(bits, radix);
    }

    /** Formats an unsigned {@code long} as base-10 text. */
    public static String toUnsignedString(@Unsigned long bits) {
        return Long.toUnsignedString(bits);
    }

    /** Formats an unsigned {@code long} in {@code radix}. */
    public static String toUnsignedString(@Unsigned long bits, int radix) {
        return Long.toUnsignedString(bits, radix);
    }

    /** Formats an unsigned {@code byte} as 2 lowercase hexadecimal digits. */
    public static String toFixedHex(@Unsigned byte bits) {
        return UnsignedText.fixedHexString(bits, 2);
    }

    /** Formats an unsigned {@code short} as 4 lowercase hexadecimal digits. */
    public static String toFixedHex(@Unsigned short bits) {
        return UnsignedText.fixedHexString(bits, 4);
    }

    /** Formats an unsigned {@code int} as 8 lowercase hexadecimal digits. */
    public static String toFixedHex(@Unsigned int bits) {
        return UnsignedText.fixedHexString(bits, 8);
    }

    /** Formats an unsigned {@code long} as 16 lowercase hexadecimal digits. */
    public static String toFixedHex(@Unsigned long bits) {
        return UnsignedText.fixedHexString(bits, 16);
    }

    /** Returns the number of ASCII decimal digits required to format unsigned {@code byte}. */
    public static int decimalLength(@Unsigned byte bits) {
        int value = toUnsignedInt(bits);
        if (value < 10) {
            return 1;
        }
        return value < 100 ? 2 : 3;
    }

    /** Returns the number of ASCII decimal digits required to format unsigned {@code short}. */
    public static int decimalLength(@Unsigned short bits) {
        return decimalLength(toUnsignedLong(bits));
    }

    /** Returns the number of ASCII decimal digits required to format unsigned {@code int}. */
    public static int decimalLength(@Unsigned int bits) {
        return decimalLength(toUnsignedLong(bits));
    }

    /** Returns the number of ASCII decimal digits required to format unsigned {@code long}. */
    public static int decimalLength(@Unsigned long bits) {
        return UnsignedText.decimalLength(bits);
    }

    static void checkBounds(int length, int offset, int size) {
        if (offset < 0 || offset > length - size) {
            throw new IndexOutOfBoundsException("offset=" + offset + ", size=" + size + ", length=" + length);
        }
    }

    /** Writes an unsigned {@code byte} as ASCII decimal digits and returns bytes written. */
    public static int writeAscii(byte[] dst, int off, @Unsigned byte bits) {
        return UnsignedText.writeDecimal(dst, off, toUnsignedInt(bits), decimalLength(bits));
    }

    /** Writes an unsigned {@code short} as ASCII decimal digits and returns bytes written. */
    public static int writeAscii(byte[] dst, int off, @Unsigned short bits) {
        return writeAscii(dst, off, toUnsignedLong(bits));
    }

    /** Writes an unsigned {@code int} as ASCII decimal digits and returns bytes written. */
    public static int writeAscii(byte[] dst, int off, @Unsigned int bits) {
        return writeAscii(dst, off, toUnsignedLong(bits));
    }

    /** Writes an unsigned {@code long} as ASCII decimal digits and returns bytes written. */
    public static int writeAscii(byte[] dst, int off, @Unsigned long bits) {
        return UnsignedText.writeDecimal(dst, off, bits, decimalLength(bits));
    }

    /** Writes an unsigned {@code byte} as 2 lowercase ASCII hex digits. */
    public static int writeFixedHexAscii(byte[] dst, int off, @Unsigned byte bits) {
        return UnsignedText.writeFixedHex(dst, off, bits, 2);
    }

    /** Writes an unsigned {@code short} as 4 lowercase ASCII hex digits. */
    public static int writeFixedHexAscii(byte[] dst, int off, @Unsigned short bits) {
        return UnsignedText.writeFixedHex(dst, off, bits, 4);
    }

    /** Writes an unsigned {@code int} as 8 lowercase ASCII hex digits. */
    public static int writeFixedHexAscii(byte[] dst, int off, @Unsigned int bits) {
        return UnsignedText.writeFixedHex(dst, off, bits, 8);
    }

    /** Writes an unsigned {@code long} as 16 lowercase ASCII hex digits. */
    public static int writeFixedHexAscii(byte[] dst, int off, @Unsigned long bits) {
        return UnsignedText.writeFixedHex(dst, off, bits, 16);
    }
}
