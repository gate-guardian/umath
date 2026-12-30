// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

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
 * <p>Choose how to handle overflow and underflow for addition, subtraction and multiplication.
 * <ul>
 *   <li>{@code add}, {@code sub} and {@code mul} wrap modulo 2<sup>W</sup>
 *       for operands of width W.</li>
 *   <li>Methods ending in {@code Saturated} clamp results to {@code [0, MAX]}.</li>
 *   <li>Methods ending in {@code Exact} throw {@link ArithmeticException}.</li>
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
    public static @Unsigned byte add(@Unsigned byte a, @Unsigned byte b) {
        return (byte) (a + b);
    }

    /** Returns {@code (a + b) mod 2^16}. */
    public static @Unsigned short add(@Unsigned short a, @Unsigned short b) {
        return (short) (a + b);
    }

    /** Returns {@code (a + b) mod 2^32}. */
    public static @Unsigned int add(@Unsigned int a, @Unsigned int b) {
        return a + b;
    }

    /** Returns {@code (a + b) mod 2^64}. */
    public static @Unsigned long add(@Unsigned long a, @Unsigned long b) {
        return a + b;
    }

    /** Returns {@code (a - b) mod 2^8}. */
    public static @Unsigned byte sub(@Unsigned byte a, @Unsigned byte b) {
        return (byte) (a - b);
    }

    /** Returns {@code (a - b) mod 2^16}. */
    public static @Unsigned short sub(@Unsigned short a, @Unsigned short b) {
        return (short) (a - b);
    }

    /** Returns {@code (a - b) mod 2^32}. */
    public static @Unsigned int sub(@Unsigned int a, @Unsigned int b) {
        return a - b;
    }

    /** Returns {@code (a - b) mod 2^64}. */
    public static @Unsigned long sub(@Unsigned long a, @Unsigned long b) {
        return a - b;
    }

    /** Returns {@code (a * b) mod 2^8}. */
    public static @Unsigned byte mul(@Unsigned byte a, @Unsigned byte b) {
        return (byte) (a * b);
    }

    /** Returns {@code (a * b) mod 2^16}. */
    public static @Unsigned short mul(@Unsigned short a, @Unsigned short b) {
        return (short) (a * b);
    }

    /** Returns {@code (a * b) mod 2^32}. */
    public static @Unsigned int mul(@Unsigned int a, @Unsigned int b) {
        return a * b;
    }

    /** Returns {@code (a * b) mod 2^64}. */
    public static @Unsigned long mul(@Unsigned long a, @Unsigned long b) {
        return a * b;
    }

    /** Returns {@code min(a + b, 255)}. */
    public static @Unsigned byte addSaturated(@Unsigned byte a, @Unsigned byte b) {
        return (byte) Math.min((a & 0xFF) + (b & 0xFF), 0xFF);
    }

    /** Returns {@code min(a + b, 65535)}. */
    public static @Unsigned short addSaturated(@Unsigned short a, @Unsigned short b) {
        return (short) Math.min((a & 0xFFFF) + (b & 0xFFFF), 0xFFFF);
    }

    /** Returns {@code min(a + b, 2^32 - 1)}. */
    public static @Unsigned int addSaturated(@Unsigned int a, @Unsigned int b) {
        return (int) Math.min((a & 0xFFFF_FFFFL) + (b & 0xFFFF_FFFFL), 0xFFFF_FFFFL);
    }

    /** Returns {@code min(a + b, 2^64 - 1)}. */
    public static @Unsigned long addSaturated(@Unsigned long a, @Unsigned long b) {
        long sum = a + b;
        return lt(sum, a) ? -1L : sum;
    }

    /** Adds a signed offset to unsigned {@code a}, clamping to {@code [0, 255]}. */
    public static @Unsigned byte offsetSaturated(@Unsigned byte a, int delta) {
        return (byte) Math.min(0xFFL, Math.max(0L, toUnsignedLong(a) + delta));
    }

    /** Adds a signed offset to unsigned {@code a}, clamping to {@code [0, 65535]}. */
    public static @Unsigned short offsetSaturated(@Unsigned short a, int delta) {
        return (short) Math.min(0xFFFFL, Math.max(0L, toUnsignedLong(a) + delta));
    }

    /** Adds a signed offset to unsigned {@code a}, clamping to {@code [0, 2^32 - 1]}. */
    public static @Unsigned int offsetSaturated(@Unsigned int a, int delta) {
        return (int) Math.min(0xFFFF_FFFFL, Math.max(0L, toUnsignedLong(a) + delta));
    }

    /** Adds a signed offset to unsigned {@code a}, clamping to {@code [0, 2^64 - 1]}. */
    public static @Unsigned long offsetSaturated(@Unsigned long a, long delta) {
        // Negating Long.MIN_VALUE gives the unsigned magnitude 2^63 in raw bits.
        return delta < 0L ? subSaturated(a, -delta) : addSaturated(a, delta);
    }

    /** Returns {@code max(a - b, 0)}. */
    public static @Unsigned byte subSaturated(@Unsigned byte a, @Unsigned byte b) {
        return (byte) Math.max((a & 0xFF) - (b & 0xFF), 0);
    }

    /** Returns {@code max(a - b, 0)}. */
    public static @Unsigned short subSaturated(@Unsigned short a, @Unsigned short b) {
        return (short) Math.max((a & 0xFFFF) - (b & 0xFFFF), 0);
    }

    /** Returns {@code max(a - b, 0)}. */
    public static @Unsigned int subSaturated(@Unsigned int a, @Unsigned int b) {
        return (int) Math.max((a & 0xFFFF_FFFFL) - (b & 0xFFFF_FFFFL), 0L);
    }

    /** Returns {@code max(a - b, 0)}. */
    public static @Unsigned long subSaturated(@Unsigned long a, @Unsigned long b) {
        return subUnderflows(a, b) ? 0L : sub(a, b);
    }

    /** Returns {@code min(a * b, 255)}. */
    public static @Unsigned byte mulSaturated(@Unsigned byte a, @Unsigned byte b) {
        return (byte) Math.min((a & 0xFF) * (b & 0xFF), 0xFF);
    }

    /** Returns {@code min(a * b, 65535)}. */
    public static @Unsigned short mulSaturated(@Unsigned short a, @Unsigned short b) {
        int product = mulFull(a, b);
        return (product >>> 16) != 0 ? -1 : (short) product;
    }

    /** Returns {@code min(a * b, 2^32 - 1)}. */
    public static @Unsigned int mulSaturated(@Unsigned int a, @Unsigned int b) {
        long product = mulFull(a, b);
        return (product >>> 32) != 0L ? -1 : (int) product;
    }

    /** Returns {@code min(a * b, 2^64 - 1)}. */
    public static @Unsigned long mulSaturated(@Unsigned long a, @Unsigned long b) {
        return mulOverflows(a, b) ? -1L : mul(a, b);
    }

    /** Returns {@code a + b}, throwing {@link ArithmeticException} on u8 overflow. */
    public static @Unsigned byte addExact(@Unsigned byte a, @Unsigned byte b) {
        if (addOverflows(a, b)) {
            throw new ArithmeticException("u8 add overflow");
        }
        return add(a, b);
    }

    /** Returns {@code a + b}, throwing {@link ArithmeticException} on u16 overflow. */
    public static @Unsigned short addExact(@Unsigned short a, @Unsigned short b) {
        if (addOverflows(a, b)) {
            throw new ArithmeticException("u16 add overflow");
        }
        return add(a, b);
    }

    /** Returns {@code a + b}, throwing {@link ArithmeticException} on u32 overflow. */
    public static @Unsigned int addExact(@Unsigned int a, @Unsigned int b) {
        if (addOverflows(a, b)) {
            throw new ArithmeticException("u32 add overflow");
        }
        return add(a, b);
    }

    /** Returns {@code a + b}, throwing {@link ArithmeticException} on u64 overflow. */
    public static @Unsigned long addExact(@Unsigned long a, @Unsigned long b) {
        if (addOverflows(a, b)) {
            throw new ArithmeticException("u64 add overflow");
        }
        return add(a, b);
    }

    /** Returns {@code a - b}, throwing {@link ArithmeticException} on u8 underflow. */
    public static @Unsigned byte subExact(@Unsigned byte a, @Unsigned byte b) {
        if (subUnderflows(a, b)) {
            throw new ArithmeticException("u8 sub underflow");
        }
        return sub(a, b);
    }

    /** Returns {@code a - b}, throwing {@link ArithmeticException} on u16 underflow. */
    public static @Unsigned short subExact(@Unsigned short a, @Unsigned short b) {
        if (subUnderflows(a, b)) {
            throw new ArithmeticException("u16 sub underflow");
        }
        return sub(a, b);
    }

    /** Returns {@code a - b}, throwing {@link ArithmeticException} on u32 underflow. */
    public static @Unsigned int subExact(@Unsigned int a, @Unsigned int b) {
        if (subUnderflows(a, b)) {
            throw new ArithmeticException("u32 sub underflow");
        }
        return sub(a, b);
    }

    /** Returns {@code a - b}, throwing {@link ArithmeticException} on u64 underflow. */
    public static @Unsigned long subExact(@Unsigned long a, @Unsigned long b) {
        if (subUnderflows(a, b)) {
            throw new ArithmeticException("u64 sub underflow");
        }
        return sub(a, b);
    }

    /** Returns {@code a * b}, throwing {@link ArithmeticException} on u8 overflow. */
    public static @Unsigned byte mulExact(@Unsigned byte a, @Unsigned byte b) {
        int product = (a & 0xFF) * (b & 0xFF);
        if (product > 0xFF) {
            throw new ArithmeticException("u8 mul overflow");
        }
        return (byte) product;
    }

    /** Returns {@code a * b}, throwing {@link ArithmeticException} on u16 overflow. */
    public static @Unsigned short mulExact(@Unsigned short a, @Unsigned short b) {
        int product = mulFull(a, b);
        if ((product >>> 16) != 0) {
            throw new ArithmeticException("u16 mul overflow");
        }
        return (short) product;
    }

    /** Returns {@code a * b}, throwing {@link ArithmeticException} on u32 overflow. */
    public static @Unsigned int mulExact(@Unsigned int a, @Unsigned int b) {
        long product = mulFull(a, b);
        if ((product >>> 32) != 0L) {
            throw new ArithmeticException("u32 mul overflow");
        }
        return (int) product;
    }

    /** Returns {@code a * b}, throwing {@link ArithmeticException} on u64 overflow. */
    public static @Unsigned long mulExact(@Unsigned long a, @Unsigned long b) {
        if (mulOverflows(a, b)) {
            throw new ArithmeticException("u64 mul overflow");
        }
        return mul(a, b);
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
        int product = mulFull(a, b);
        return (product >>> 16) != 0 ? -1 : product;
    }

    /** Returns {@code a * b} in {@code [0, 0xFFFF_FFFFL]}, or {@code -1L} on overflow. */
    public static long checkedMul(@Unsigned int a, @Unsigned int b) {
        long p = mulFull(a, b);
        return (p >>> 32) != 0L ? -1L : p;
    }

    /** Returns {@code true} if unsigned {@code byte} addition {@code a + b} overflows. */
    public static boolean addOverflows(@Unsigned byte a, @Unsigned byte b) {
        return (a & 0xFF) + (b & 0xFF) > 0xFF;
    }

    /** Returns {@code true} if unsigned {@code short} addition {@code a + b} overflows. */
    public static boolean addOverflows(@Unsigned short a, @Unsigned short b) {
        return (a & 0xFFFF) + (b & 0xFFFF) > 0xFFFF;
    }

    /** Returns {@code true} if unsigned {@code int} addition {@code a + b} overflows. */
    public static boolean addOverflows(@Unsigned int a, @Unsigned int b) {
        return lt(a + b, a);
    }

    /** Returns {@code true} if unsigned {@code long} addition {@code a + b} overflows. */
    public static boolean addOverflows(@Unsigned long a, @Unsigned long b) {
        return lt(a + b, a);
    }

    /** Returns {@code true} if unsigned {@code byte} subtraction {@code a - b} underflows. */
    public static boolean subUnderflows(@Unsigned byte a, @Unsigned byte b) {
        return lt(a, b);
    }

    /** Returns {@code true} if unsigned {@code short} subtraction {@code a - b} underflows. */
    public static boolean subUnderflows(@Unsigned short a, @Unsigned short b) {
        return lt(a, b);
    }

    /** Returns {@code true} if unsigned {@code int} subtraction {@code a - b} underflows. */
    public static boolean subUnderflows(@Unsigned int a, @Unsigned int b) {
        return lt(a, b);
    }

    /** Returns {@code true} if unsigned {@code long} subtraction {@code a - b} underflows. */
    public static boolean subUnderflows(@Unsigned long a, @Unsigned long b) {
        return lt(a, b);
    }

    /** Returns {@code true} if unsigned {@code byte} multiplication {@code a * b} overflows. */
    public static boolean mulOverflows(@Unsigned byte a, @Unsigned byte b) {
        return (a & 0xFF) * (b & 0xFF) > 0xFF;
    }

    /** Returns {@code true} if unsigned {@code short} multiplication {@code a * b} overflows. */
    public static boolean mulOverflows(@Unsigned short a, @Unsigned short b) {
        return (mulFull(a, b) >>> 16) != 0;
    }

    /** Returns {@code true} if unsigned {@code int} multiplication {@code a * b} overflows. */
    public static boolean mulOverflows(@Unsigned int a, @Unsigned int b) {
        return mulHigh(a, b) != 0;
    }

    /** Returns {@code true} if unsigned {@code long} multiplication {@code a * b} overflows. */
    public static boolean mulOverflows(@Unsigned long a, @Unsigned long b) {
        return mulHigh(a, b) != 0L;
    }

    /** Returns the full 16-bit unsigned product of two unsigned bytes (raw bits). */
    public static @Unsigned short mulFull(@Unsigned byte a, @Unsigned byte b) {
        return (short) ((a & 0xFF) * (b & 0xFF));
    }

    /** Returns the full 32-bit unsigned product of two unsigned shorts (raw bits). */
    public static @Unsigned int mulFull(@Unsigned short a, @Unsigned short b) {
        return (a & 0xFFFF) * (b & 0xFFFF);
    }

    /** Returns the full 64-bit unsigned product of two unsigned ints (raw bits). */
    public static @Unsigned long mulFull(@Unsigned int a, @Unsigned int b) {
        return (a & 0xFFFF_FFFFL) * (b & 0xFFFF_FFFFL);
    }

    /** Returns the full 128-bit unsigned product of two unsigned longs. */
    public static U128 mulFull(@Unsigned long a, @Unsigned long b) {
        return U128.fromBits(mulHigh(a, b), a * b);
    }

    /** Returns the high 32 bits of the unsigned 64-bit product {@code a * b}. */
    public static @Unsigned int mulHigh(@Unsigned int a, @Unsigned int b) {
        return (int) (mulFull(a, b) >>> 32);
    }

    /** Returns the high 64 bits of the unsigned 128-bit product {@code a * b}. */
    public static @Unsigned long mulHigh(@Unsigned long a, @Unsigned long b) {
        return U64Math.mulHigh(a, b);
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
            throw invalidClampRange(toUnsignedLong(min), toUnsignedLong(max));
        }
        return lt(value, min) ? min : (gt(value, max) ? max : value);
    }

    /** Clamps unsigned {@code value} into {@code [min, max]}. */
    public static @Unsigned short clamp(@Unsigned short value, @Unsigned short min, @Unsigned short max) {
        if (gt(min, max)) {
            throw invalidClampRange(toUnsignedLong(min), toUnsignedLong(max));
        }
        return lt(value, min) ? min : (gt(value, max) ? max : value);
    }

    /** Clamps unsigned {@code value} into {@code [min, max]}. */
    public static @Unsigned int clamp(@Unsigned int value, @Unsigned int min, @Unsigned int max) {
        if (gt(min, max)) {
            throw invalidClampRange(toUnsignedLong(min), toUnsignedLong(max));
        }
        return lt(value, min) ? min : (gt(value, max) ? max : value);
    }

    /** Clamps unsigned {@code value} into {@code [min, max]}. */
    public static @Unsigned long clamp(@Unsigned long value, @Unsigned long min, @Unsigned long max) {
        if (gt(min, max)) {
            throw invalidClampRange(min, max);
        }
        return lt(value, min) ? min : (gt(value, max) ? max : value);
    }

    private static IllegalArgumentException invalidClampRange(@Unsigned long min, @Unsigned long max) {
        return new IllegalArgumentException(
                "min (" + toUnsignedString(min) + ") > max (" + toUnsignedString(max) + ")");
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
    public static @Unsigned byte sqrt(@Unsigned byte x) {
        return (byte) Math.sqrt(toUnsignedDouble(x));
    }

    /** Returns the integer square root of unsigned {@code x}, rounded down. */
    public static @Unsigned short sqrt(@Unsigned short x) {
        return (short) Math.sqrt(toUnsignedDouble(x));
    }

    /** Returns the integer square root of unsigned {@code x}, rounded down. */
    public static @Unsigned int sqrt(@Unsigned int x) {
        return (int) Math.sqrt(toUnsignedDouble(x));
    }

    /** Returns the integer square root of unsigned {@code x}, rounded down. */
    public static @Unsigned long sqrt(@Unsigned long x) {
        long root = (long) Math.sqrt(toUnsignedDouble(x));
        // Rounding can lift a value just below a square to the next root.
        // Only the estimate 2^32 has a square that does not fit in an unsigned long.
        return root == (1L << 32) || gt(root * root, x) ? root - 1L : root;
    }

    /** Returns {@code floor(log2(x))}, throwing {@link ArithmeticException} for zero. */
    public static int log2(@Unsigned byte x) {
        return log2(toUnsignedInt(x));
    }

    /** Returns {@code floor(log2(x))}, throwing {@link ArithmeticException} for zero. */
    public static int log2(@Unsigned short x) {
        return log2(toUnsignedInt(x));
    }

    /** Returns {@code floor(log2(x))}, throwing {@link ArithmeticException} for zero. */
    public static int log2(@Unsigned int x) {
        if (x == 0) {
            throw new ArithmeticException("Logarithm of zero");
        }
        return Integer.SIZE - 1 - leadingZeros(x);
    }

    /** Returns {@code floor(log2(x))}, throwing {@link ArithmeticException} for zero. */
    public static int log2(@Unsigned long x) {
        if (x == 0L) {
            throw new ArithmeticException("Logarithm of zero");
        }
        return Long.SIZE - 1 - leadingZeros(x);
    }

    /** Returns {@code floor(log10(x))}, throwing {@link ArithmeticException} for zero. */
    public static int log10(@Unsigned byte x) {
        return log10(toUnsignedLong(x));
    }

    /** Returns {@code floor(log10(x))}, throwing {@link ArithmeticException} for zero. */
    public static int log10(@Unsigned short x) {
        return log10(toUnsignedLong(x));
    }

    /** Returns {@code floor(log10(x))}, throwing {@link ArithmeticException} for zero. */
    public static int log10(@Unsigned int x) {
        return log10(toUnsignedLong(x));
    }

    /** Returns {@code floor(log10(x))}, throwing {@link ArithmeticException} for zero. */
    public static int log10(@Unsigned long x) {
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
        return U64Math.div(a, b);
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
        return U64Math.rem(a, b);
    }

    /** Returns {@code ceil(a / b)} for unsigned bytes without overflow. */
    public static @Unsigned byte ceilDiv(@Unsigned byte a, @Unsigned byte b) {
        int dividend = toUnsignedInt(a);
        int divisor = toUnsignedInt(b);
        return (byte) ((dividend + divisor - 1) / divisor);
    }

    /** Returns {@code ceil(a / b)} for unsigned shorts without overflow. */
    public static @Unsigned short ceilDiv(@Unsigned short a, @Unsigned short b) {
        int dividend = toUnsignedInt(a);
        int divisor = toUnsignedInt(b);
        return (short) ((dividend + divisor - 1) / divisor);
    }

    /** Returns {@code ceil(a / b)} for unsigned ints without overflow. */
    public static @Unsigned int ceilDiv(@Unsigned int a, @Unsigned int b) {
        int quotient = div(a, b);
        return quotient * b == a ? quotient : quotient + 1;
    }

    /** Returns {@code ceil(a / b)} for unsigned longs without overflow. */
    public static @Unsigned long ceilDiv(@Unsigned long a, @Unsigned long b) {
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
        return remainder == 0 ? value : addExact(value, sub(multiple, remainder));
    }

    /**
     * Rounds unsigned {@code value} up to a multiple of {@code multiple}.
     *
     * @throws ArithmeticException if {@code multiple == 0} or the result overflows {@code u16}
     */
    public static @Unsigned short nextMultipleOf(@Unsigned short value, @Unsigned short multiple) {
        short remainder = rem(value, multiple);
        return remainder == 0 ? value : addExact(value, sub(multiple, remainder));
    }

    /**
     * Rounds unsigned {@code value} up to a multiple of {@code multiple}.
     *
     * @throws ArithmeticException if {@code multiple == 0} or the result overflows {@code u32}
     */
    public static @Unsigned int nextMultipleOf(@Unsigned int value, @Unsigned int multiple) {
        int remainder = rem(value, multiple);
        return remainder == 0 ? value : addExact(value, sub(multiple, remainder));
    }

    /**
     * Rounds unsigned {@code value} up to a multiple of {@code multiple}.
     *
     * @throws ArithmeticException if {@code multiple == 0} or the result overflows {@code u64}
     */
    public static @Unsigned long nextMultipleOf(@Unsigned long value, @Unsigned long multiple) {
        long remainder = rem(value, multiple);
        return remainder == 0L ? value : addExact(value, sub(multiple, remainder));
    }

    /** Returns {@code true} if unsigned {@code x} is a power of two. */
    public static boolean isPow2(@Unsigned byte x) {
        return isPow2(toUnsignedInt(x));
    }

    /** Returns {@code true} if unsigned {@code x} is a power of two. */
    public static boolean isPow2(@Unsigned short x) {
        return isPow2(toUnsignedInt(x));
    }

    /** Returns {@code true} if unsigned {@code x} is a power of two. */
    public static boolean isPow2(@Unsigned int x) {
        return x != 0 && (x & (x - 1)) == 0;
    }

    /** Returns {@code true} if unsigned {@code x} is a power of two. */
    public static boolean isPow2(@Unsigned long x) {
        return x != 0L && (x & (x - 1L)) == 0L;
    }

    /**
     * Returns the smallest power of two greater than or equal to unsigned {@code x} ({@code 0 -> 1}).
     *
     * @throws ArithmeticException if {@code x > 128}
     */
    public static @Unsigned byte nextPow2(@Unsigned byte x) {
        int power = nextPow2(toUnsignedInt(x));
        if (power > 0xFF) {
            throw new ArithmeticException("u8 nextPow2 overflow");
        }
        return (byte) power;
    }

    /**
     * Returns the smallest power of two greater than or equal to unsigned {@code x} ({@code 0 -> 1}).
     *
     * @throws ArithmeticException if {@code x > 32768}
     */
    public static @Unsigned short nextPow2(@Unsigned short x) {
        int power = nextPow2(toUnsignedInt(x));
        if (power > 0xFFFF) {
            throw new ArithmeticException("u16 nextPow2 overflow");
        }
        return (short) power;
    }

    /**
     * Returns the smallest power of two greater than or equal to unsigned {@code x} ({@code 0 -> 1}).
     *
     * @throws ArithmeticException if {@code x > 2^31}
     */
    public static @Unsigned int nextPow2(@Unsigned int x) {
        if (x == 0) {
            return 1;
        }
        int lz = Integer.numberOfLeadingZeros(x - 1);
        if (lz == 0) {
            throw new ArithmeticException("u32 nextPow2 overflow");
        }
        return 1 << (32 - lz);
    }

    /**
     * Returns the smallest power of two greater than or equal to unsigned {@code x} ({@code 0 -> 1}).
     *
     * @throws ArithmeticException if {@code x > 2^63}
     */
    public static @Unsigned long nextPow2(@Unsigned long x) {
        if (x == 0L) {
            return 1L;
        }
        int lz = Long.numberOfLeadingZeros(x - 1L);
        if (lz == 0) {
            throw new ArithmeticException("u64 nextPow2 overflow");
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
        return Integer.numberOfTrailingZeros((x & 0xFF) | 0x100);
    }

    /** Returns the number of trailing zero bits in the 16-bit value {@code x} ({@code 16} for 0). */
    public static int trailingZeros(@Unsigned short x) {
        return Integer.numberOfTrailingZeros((x & 0xFFFF) | 0x1_0000);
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
    public static int bitCount(@Unsigned byte x) {
        return Integer.bitCount(x & 0xFF);
    }

    /** Returns the population count (number of set bits) of the 16-bit value {@code x}. */
    public static int bitCount(@Unsigned short x) {
        return Integer.bitCount(x & 0xFFFF);
    }

    /** Returns the population count (number of set bits) of {@code x}. */
    public static int bitCount(@Unsigned int x) {
        return Integer.bitCount(x);
    }

    /** Returns the population count (number of set bits) of {@code x}. */
    public static int bitCount(@Unsigned long x) {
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
        return UIntrinsics.readU16BE(buf, off);
    }

    /** Reads a little-endian {@code u16} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned short readU16LE(byte[] buf, int off) {
        return UIntrinsics.readU16LE(buf, off);
    }

    /** Reads a big-endian {@code u32} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned int readU32BE(byte[] buf, int off) {
        return UIntrinsics.readU32BE(buf, off);
    }

    /** Reads a little-endian {@code u32} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned int readU32LE(byte[] buf, int off) {
        return UIntrinsics.readU32LE(buf, off);
    }

    /** Reads a big-endian {@code u64} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned long readU64BE(byte[] buf, int off) {
        return UIntrinsics.readU64BE(buf, off);
    }

    /** Reads a little-endian {@code u64} (raw bits) from {@code buf} at {@code off}. */
    public static @Unsigned long readU64LE(byte[] buf, int off) {
        return UIntrinsics.readU64LE(buf, off);
    }

    /** Writes a big-endian {@code u16} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU16BE(byte[] buf, int off, @Unsigned short bits) {
        UIntrinsics.writeU16BE(buf, off, bits);
    }

    /** Writes a little-endian {@code u16} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU16LE(byte[] buf, int off, @Unsigned short bits) {
        UIntrinsics.writeU16LE(buf, off, bits);
    }

    /** Writes a big-endian {@code u32} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU32BE(byte[] buf, int off, @Unsigned int bits) {
        UIntrinsics.writeU32BE(buf, off, bits);
    }

    /** Writes a little-endian {@code u32} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU32LE(byte[] buf, int off, @Unsigned int bits) {
        UIntrinsics.writeU32LE(buf, off, bits);
    }

    /** Writes a big-endian {@code u64} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU64BE(byte[] buf, int off, @Unsigned long bits) {
        UIntrinsics.writeU64BE(buf, off, bits);
    }

    /** Writes a little-endian {@code u64} (raw bits) to {@code buf} at {@code off}. */
    public static void writeU64LE(byte[] buf, int off, @Unsigned long bits) {
        UIntrinsics.writeU64LE(buf, off, bits);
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
        @Unsigned int value = parseU32(s, begin, end, radix);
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
        @Unsigned int value = parseU32(s, begin, end, radix);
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
        return UText.parseUnsignedInt(s, begin, end, radix);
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
        return UText.parseUnsignedLong(s, begin, end, radix);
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
        return UText.fixedHexString(bits, 2);
    }

    /** Formats an unsigned {@code short} as 4 lowercase hexadecimal digits. */
    public static String toFixedHex(@Unsigned short bits) {
        return UText.fixedHexString(bits, 4);
    }

    /** Formats an unsigned {@code int} as 8 lowercase hexadecimal digits. */
    public static String toFixedHex(@Unsigned int bits) {
        return UText.fixedHexString(bits, 8);
    }

    /** Formats an unsigned {@code long} as 16 lowercase hexadecimal digits. */
    public static String toFixedHex(@Unsigned long bits) {
        return UText.fixedHexString(bits, 16);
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
        return UText.decimalLength(toUnsignedInt(bits));
    }

    /** Returns the number of ASCII decimal digits required to format unsigned {@code int}. */
    public static int decimalLength(@Unsigned int bits) {
        return UText.decimalLength(bits);
    }

    /** Returns the number of ASCII decimal digits required to format unsigned {@code long}. */
    public static int decimalLength(@Unsigned long bits) {
        return UText.decimalLength(bits);
    }

    static void checkBounds(int length, int offset, int size) {
        if (offset < 0 || offset > length - size) {
            throw new IndexOutOfBoundsException("offset=" + offset + ", size=" + size + ", length=" + length);
        }
    }

    /** Writes an unsigned {@code byte} as ASCII decimal digits and returns bytes written. */
    public static int writeDecAscii(byte[] dst, int off, @Unsigned byte bits) {
        return UText.writeDecimal(dst, off, toUnsignedInt(bits), decimalLength(bits));
    }

    /** Writes an unsigned {@code short} as ASCII decimal digits and returns bytes written. */
    public static int writeDecAscii(byte[] dst, int off, @Unsigned short bits) {
        return writeDecAscii(dst, off, toUnsignedLong(bits));
    }

    /** Writes an unsigned {@code int} as ASCII decimal digits and returns bytes written. */
    public static int writeDecAscii(byte[] dst, int off, @Unsigned int bits) {
        return writeDecAscii(dst, off, toUnsignedLong(bits));
    }

    /** Writes an unsigned {@code long} as ASCII decimal digits and returns bytes written. */
    public static int writeDecAscii(byte[] dst, int off, @Unsigned long bits) {
        return UText.writeDecimal(dst, off, bits, decimalLength(bits));
    }

    /** Writes an unsigned {@code byte} as 2 lowercase ASCII hex digits. */
    public static int writeHexAscii(byte[] dst, int off, @Unsigned byte bits) {
        return UText.writeFixedHex(dst, off, bits, 2);
    }

    /** Writes an unsigned {@code short} as 4 lowercase ASCII hex digits. */
    public static int writeHexAscii(byte[] dst, int off, @Unsigned short bits) {
        return UText.writeFixedHex(dst, off, bits, 4);
    }

    /** Writes an unsigned {@code int} as 8 lowercase ASCII hex digits. */
    public static int writeHexAscii(byte[] dst, int off, @Unsigned int bits) {
        return UText.writeFixedHex(dst, off, bits, 8);
    }

    /** Writes an unsigned {@code long} as 16 lowercase ASCII hex digits. */
    public static int writeHexAscii(byte[] dst, int off, @Unsigned long bits) {
        return UText.writeFixedHex(dst, off, bits, 16);
    }
}
