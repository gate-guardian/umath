// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import static dev.gateguardian.umath.UText.DECIMAL_GROUP_DIGITS;
import static dev.gateguardian.umath.UText.TEN_POW_19;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * An immutable unsigned 128-bit integer in {@code [0, 2^128 - 1]}.
 *
 * <p>This class is value-based. Compare instances with {@link #equals(Object)}.
 */
public final class U128 implements Comparable<U128> {
    public static final int BITS = 128;
    public static final int BYTES = BITS / Byte.SIZE;

    public static final U128 ZERO = new U128(0L, 0L);
    public static final U128 ONE = new U128(0L, 1L);
    public static final U128 MAX = new U128(-1L, -1L);

    private static final int MAX_DECIMAL_DIGITS = 39;
    private static final long V_TEN_POW_19 = 0xD83C_94FB_6D2A_C34AL;
    private static final long TWO_E19_MINUS_2_64 = 1_553_255_926_290_448_384L;
    private static final long THREE_E19_MINUS_2_64 = 0xA055_690D_9DB8_0000L;

    private static final long[] POW10_HI = new long[MAX_DECIMAL_DIGITS];
    private static final long[] POW10_LO = new long[MAX_DECIMAL_DIGITS];

    static {
        long pHi = 0L;
        long pLo = 1L;
        for (int i = 0; i < MAX_DECIMAL_DIGITS; i++) {
            POW10_HI[i] = pHi;
            POW10_LO[i] = pLo;
            long nextLo = pLo * 10L;
            long nextHi = pHi * 10L + UMath.mulHigh(pLo, 10L);
            pHi = nextHi;
            pLo = nextLo;
        }
    }

    private static final class Radix {
        static final long[] BASE = new long[Character.MAX_RADIX + 1];
        static final int[] DIGITS = new int[Character.MAX_RADIX + 1];
        static final int[] SHIFT = new int[Character.MAX_RADIX + 1];
        static final long[] NORMALIZED = new long[Character.MAX_RADIX + 1];
        static final long[] RECIPROCAL = new long[Character.MAX_RADIX + 1];

        static {
            for (int radix = Character.MIN_RADIX; radix <= Character.MAX_RADIX; radix++) {
                long limit = UMath.div(-1L, radix);
                long power = 1L;
                while (UMath.le(power, limit)) {
                    power *= radix;
                    DIGITS[radix]++;
                }
                BASE[radix] = power;
                int shift = Long.numberOfLeadingZeros(power);
                long normalized = power << shift;
                SHIFT[radix] = shift;
                NORMALIZED[radix] = normalized;
                // Subtract d * 2^64 before dividing 2^128 - 1 by d. The high limb ~d is below d.
                RECIPROCAL[radix] = divideToLong(~normalized, -1L, normalized);
            }
        }
    }

    private final @Unsigned long hi;
    private final @Unsigned long lo;

    private U128(@Unsigned long hi, @Unsigned long lo) {
        this.hi = hi;
        this.lo = lo;
    }

    /** Constructs a {@code U128} from raw high and low 64-bit limbs. */
    public static U128 fromBits(@Unsigned long hi, @Unsigned long lo) {
        return new U128(hi, lo);
    }

    /** Constructs a {@code U128} from high and low {@link U64} limbs. */
    public static U128 fromParts(U64 hi, U64 lo) {
        return fromBits(hi.bits(), lo.bits());
    }

    /**
     * Constructs a {@code U128} from a non-negative signed {@code long}.
     *
     * @throws IllegalArgumentException if {@code value < 0}
     */
    public static U128 of(long value) {
        if (value < 0L) {
            throw new IllegalArgumentException("Negative value for U128.of: " + value);
        }
        return fromBits(0L, value);
    }

    /** Returns a {@code U128} if {@code value >= 0}, otherwise empty. */
    public static Optional<U128> tryOf(long value) {
        return value < 0L ? Optional.empty() : Optional.of(fromBits(0L, value));
    }

    /** Returns {@link #ZERO} if {@code value < 0}, otherwise {@code fromBits(0, value)}. */
    public static U128 ofSaturated(long value) {
        return value <= 0L ? ZERO : fromBits(0L, value);
    }

    /** Converts a {@link UUID} losslessly to its 128-bit unsigned representation. */
    public static U128 fromUuid(UUID uuid) {
        return fromBits(uuid.getMostSignificantBits(), uuid.getLeastSignificantBits());
    }

    /** Reads a big-endian {@code U128} from {@code buf} at {@code off}. */
    public static U128 readBE(byte[] buf, int off) {
        @Unsigned long hi = UMath.readU64BE(buf, off);
        @Unsigned long lo = UMath.readU64BE(buf, off + Long.BYTES);
        return fromBits(hi, lo);
    }

    /** Reads a little-endian {@code U128} from {@code buf} at {@code off}. */
    public static U128 readLE(byte[] buf, int off) {
        @Unsigned long lo = UMath.readU64LE(buf, off);
        @Unsigned long hi = UMath.readU64LE(buf, off + Long.BYTES);
        return fromBits(hi, lo);
    }

    /** Reads a big-endian {@code U128} from {@code buf} at absolute offset {@code off}. */
    public static U128 readBE(ByteBuffer buf, int off) {
        @Unsigned long hi = UMath.readU64BE(buf, off);
        @Unsigned long lo = UMath.readU64BE(buf, off + Long.BYTES);
        return fromBits(hi, lo);
    }

    /** Reads a little-endian {@code U128} from {@code buf} at absolute offset {@code off}. */
    public static U128 readLE(ByteBuffer buf, int off) {
        @Unsigned long lo = UMath.readU64LE(buf, off);
        @Unsigned long hi = UMath.readU64LE(buf, off + Long.BYTES);
        return fromBits(hi, lo);
    }

    /** Parses a decimal {@code U128}. */
    public static U128 parse(CharSequence s) {
        return parse(s, 0, s.length(), 10);
    }

    /** Parses a {@code U128} in {@code radix}. */
    public static U128 parse(CharSequence s, int radix) {
        return parse(s, 0, s.length(), radix);
    }

    /** Parses a {@code U128} from {@code s[begin..end)} in {@code radix}. */
    public static U128 parse(CharSequence s, int begin, int end, int radix) {
        int first = UText.firstDigitIndex(s, begin, end, radix);
        int chunkDigits = radix == 10 ? DECIMAL_GROUP_DIGITS : Radix.DIGITS[radix];
        if (end - first > chunkDigits) {
            first = UText.skipLeadingZeros(s, first, end);
        }
        if (radix == 10) {
            return parseDecimal(s, first, end);
        }
        return parseRadix(s, first, end, radix, chunkDigits);
    }

    private static U128 parseDecimal(CharSequence s, int first, int end) {
        int length = end - first;
        int index = end;
        if (length > DECIMAL_GROUP_DIGITS) {
            index = length <= 2 * DECIMAL_GROUP_DIGITS
                    ? end - DECIMAL_GROUP_DIGITS
                    : first + 1 + (length - 1) % DECIMAL_GROUP_DIGITS;
        }
        @Unsigned long hi = 0L;
        @Unsigned long lo = UText.parseDecimalGroup(s, first, index);
        while (index < end) {
            @Unsigned long group = UText.parseDecimalGroup(s, index, index + DECIMAL_GROUP_DIGITS);
            index += DECIMAL_GROUP_DIGITS;
            @Unsigned long product = lo * TEN_POW_19;
            @Unsigned long carry = UMath.mulHigh(lo, TEN_POW_19);
            lo = product + group;
            carry += UMath.lt(lo, product) ? 1L : 0L;
            // Since 10^19 exceeds 2^63, only 0 and 1 can be scaled without overflowing a limb.
            if (hi != 0L) {
                if (hi != 1L || UMath.addOverflows(TEN_POW_19, carry)) {
                    throw new NumberFormatException("Value exceeds U128 range");
                }
                carry += TEN_POW_19;
            }
            hi = carry;
        }
        // A single allocation site lets HotSpot scalar-replace results consumed inside a loop.
        return fromBits(hi, lo);
    }

    private static U128 parseRadix(CharSequence s, int first, int end, int radix, int chunkDigits) {
        if (end - first <= chunkDigits) {
            return fromBits(0L, UText.parseRadixGroup(s, first, end, radix));
        }
        // The single group above handles up to 15 hex digits. The last 16 fill the low limb.
        if (radix == 16 && end - first <= 32) {
            int split = end - 16;
            return fromBits(UText.parseRadixGroup(s, first, split, 16), UText.parseRadixGroup(s, split, end, 16));
        }
        @Unsigned long base = Radix.BASE[radix];
        int index = first + 1 + (end - first - 1) % chunkDigits;
        @Unsigned long hi = 0L;
        @Unsigned long lo = UText.parseRadixGroup(s, first, index, radix);
        while (index < end) {
            @Unsigned long group = UText.parseRadixGroup(s, index, index + chunkDigits, radix);
            index += chunkDigits;
            @Unsigned long product = lo * base;
            @Unsigned long carry = UMath.mulHigh(lo, base);
            lo = product + group;
            carry += UMath.lt(lo, product) ? 1L : 0L;
            @Unsigned long highProduct = hi * base;
            if (UMath.mulOverflows(hi, base) || UMath.addOverflows(highProduct, carry)) {
                throw new NumberFormatException("Value exceeds U128 range");
            }
            hi = highProduct + carry;
        }
        return fromBits(hi, lo);
    }

    /** Attempts to parse a decimal {@code U128}, returning empty on invalid input. */
    public static Optional<U128> tryParse(CharSequence s) {
        return tryParse(s, 10);
    }

    /** Attempts to parse a {@code U128} in {@code radix}, returning empty on invalid input. */
    public static Optional<U128> tryParse(CharSequence s, int radix) {
        try {
            return Optional.of(parse(s, radix));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Writes this {@code U128} in big-endian byte order to {@code dst[off..off+16)}. */
    public void writeBE(byte[] dst, int off) {
        UMath.checkBounds(dst.length, off, BYTES);
        UMath.writeU64BE(dst, off, hi);
        UMath.writeU64BE(dst, off + Long.BYTES, lo);
    }

    /** Writes this {@code U128} in little-endian byte order to {@code dst[off..off+16)}. */
    public void writeLE(byte[] dst, int off) {
        UMath.checkBounds(dst.length, off, BYTES);
        UMath.writeU64LE(dst, off, lo);
        UMath.writeU64LE(dst, off + Long.BYTES, hi);
    }

    /** Writes this {@code U128} in big-endian byte order at absolute offset {@code off}. */
    public void writeBE(ByteBuffer dst, int off) {
        UMath.checkBounds(dst.limit(), off, BYTES);
        UMath.writeU64BE(dst, off, hi);
        UMath.writeU64BE(dst, off + Long.BYTES, lo);
    }

    /** Writes this {@code U128} in little-endian byte order at absolute offset {@code off}. */
    public void writeLE(ByteBuffer dst, int off) {
        UMath.checkBounds(dst.limit(), off, BYTES);
        UMath.writeU64LE(dst, off, lo);
        UMath.writeU64LE(dst, off + Long.BYTES, hi);
    }

    /** Returns the raw high 64-bit limb. */
    public @Unsigned long highBits() {
        return hi;
    }

    /** Returns the raw low 64-bit limb. */
    public @Unsigned long lowBits() {
        return lo;
    }

    /** Returns the high 64-bit limb as {@link U64}. */
    public U64 high() {
        return U64.fromBits(hi);
    }

    /** Returns the low 64-bit limb as {@link U64}. */
    public U64 low() {
        return U64.fromBits(lo);
    }

    /** Converts this 128-bit value losslessly to a {@link UUID}. */
    public UUID toUuid() {
        return new UUID(hi, lo);
    }

    /** Explicitly truncates to the low 8 bits as {@link U8}. */
    public U8 truncateToU8() {
        return U8.fromBits((byte) lo);
    }

    /** Explicitly truncates to the low 16 bits as {@link U16}. */
    public U16 truncateToU16() {
        return U16.fromBits((short) lo);
    }

    /** Explicitly truncates to the low 32 bits as {@link U32}. */
    public U32 truncateToU32() {
        return U32.fromBits((int) lo);
    }

    /** Explicitly truncates to the low 64 bits as {@link U64}. */
    public U64 truncateToU64() {
        return low();
    }

    /** Safely narrows to {@link U8} if {@code <= 255}, otherwise empty. */
    public Optional<U8> tryToU8() {
        return (hi != 0L || (lo & ~0xFFL) != 0L) ? Optional.empty() : Optional.of(truncateToU8());
    }

    /** Safely narrows to {@link U16} if {@code <= 65535}, otherwise empty. */
    public Optional<U16> tryToU16() {
        return (hi != 0L || (lo & ~0xFFFFL) != 0L) ? Optional.empty() : Optional.of(truncateToU16());
    }

    /** Safely narrows to {@link U32} if {@code <= 0xFFFF_FFFFL}, otherwise empty. */
    public Optional<U32> tryToU32() {
        return (hi != 0L || (lo & ~0xFFFF_FFFFL) != 0L) ? Optional.empty() : Optional.of(truncateToU32());
    }

    /** Safely narrows to {@link U64} if high limb is zero, otherwise empty. */
    public Optional<U64> tryToU64() {
        return hi != 0L ? Optional.empty() : Optional.of(low());
    }

    /** Converts to signed {@code byte} if in {@code [0, 127]}, otherwise empty. */
    public Optional<Byte> tryToByte() {
        return (hi != 0L || UMath.gt(lo, Byte.MAX_VALUE)) ? Optional.empty() : Optional.of((byte) lo);
    }

    /** Converts to signed {@code short} if in {@code [0, 32767]}, otherwise empty. */
    public Optional<Short> tryToShort() {
        return (hi != 0L || UMath.gt(lo, Short.MAX_VALUE)) ? Optional.empty() : Optional.of((short) lo);
    }

    /** Converts to signed {@code int} if in {@code [0, Integer.MAX_VALUE]}, otherwise empty. */
    public OptionalInt tryToInt() {
        return (hi != 0L || UMath.gt(lo, Integer.MAX_VALUE)) ? OptionalInt.empty() : OptionalInt.of((int) lo);
    }

    /** Converts to signed {@code long} if in {@code [0, Long.MAX_VALUE]}, otherwise empty. */
    public OptionalLong tryToLong() {
        return (hi != 0L || lo < 0L) ? OptionalLong.empty() : OptionalLong.of(lo);
    }

    /** Returns {@code (this + other) mod 2^128}. */
    public U128 add(U128 other) {
        long loSum = lo + other.lo;
        long carry = UMath.lt(loSum, lo) ? 1L : 0L;
        return fromBits(hi + other.hi + carry, loSum);
    }

    /** Returns {@code (this - other) mod 2^128}. */
    public U128 sub(U128 other) {
        long borrow = UMath.lt(lo, other.lo) ? 1L : 0L;
        return fromBits(hi - other.hi - borrow, lo - other.lo);
    }

    /** Returns {@code (this * other) mod 2^128}. */
    public U128 mul(U128 other) {
        long high = UMath.mulHigh(lo, other.lo) + hi * other.lo + lo * other.hi;
        return fromBits(high, lo * other.lo);
    }

    /** Returns {@code min(this + other, 2^128 - 1)}. */
    public U128 addSaturated(U128 other) {
        U128 result = checkedAdd(other);
        return result == null ? MAX : result;
    }

    /** Adds a signed offset, clamping the result to {@code [ZERO, MAX]}. */
    public U128 offsetSaturated(long delta) {
        return delta < 0L ? subSaturated(fromBits(0L, -delta)) : addSaturated(fromBits(0L, delta));
    }

    /** Returns {@code max(this - other, 0)}. */
    public U128 subSaturated(U128 other) {
        U128 result = checkedSub(other);
        return result == null ? ZERO : result;
    }

    /** Returns {@code min(this * other, 2^128 - 1)}. */
    public U128 mulSaturated(U128 other) {
        U128 result = checkedMul(other);
        return result == null ? MAX : result;
    }

    /** Returns {@code this + other}, throwing {@link ArithmeticException} on overflow. */
    public U128 addExact(U128 other) {
        U128 result = checkedAdd(other);
        if (result == null) {
            throw new ArithmeticException("U128 add overflow");
        }
        return result;
    }

    /** Returns {@code this - other}, throwing {@link ArithmeticException} on underflow. */
    public U128 subExact(U128 other) {
        U128 result = checkedSub(other);
        if (result == null) {
            throw new ArithmeticException("U128 sub underflow");
        }
        return result;
    }

    /** Returns {@code this * other}, throwing {@link ArithmeticException} on overflow. */
    public U128 mulExact(U128 other) {
        U128 result = checkedMul(other);
        if (result == null) {
            throw new ArithmeticException("U128 mul overflow");
        }
        return result;
    }

    /** Returns {@code this + other}, or empty on overflow. */
    public Optional<U128> tryAdd(U128 other) {
        return Optional.ofNullable(checkedAdd(other));
    }

    /** Adds a signed offset, or returns empty if the result is outside {@code [ZERO, MAX]}. */
    public Optional<U128> tryOffset(long delta) {
        return delta < 0L ? trySub(fromBits(0L, -delta)) : tryAdd(fromBits(0L, delta));
    }

    /** Returns {@code this - other}, or empty on underflow. */
    public Optional<U128> trySub(U128 other) {
        return Optional.ofNullable(checkedSub(other));
    }

    /** Returns {@code this * other}, or empty on overflow. */
    public Optional<U128> tryMul(U128 other) {
        return Optional.ofNullable(checkedMul(other));
    }

    // A null result lets each public operation apply its own overflow policy.
    private @Nullable U128 checkedAdd(U128 other) {
        @Unsigned long loSum = lo + other.lo;
        long carry = UMath.lt(loSum, lo) ? 1L : 0L;
        @Unsigned long hiPartial = hi + other.hi;
        if (UMath.lt(hiPartial, hi) || (hiPartial == -1L && carry != 0L)) {
            return null;
        }
        return fromBits(hiPartial + carry, loSum);
    }

    private @Nullable U128 checkedSub(U128 other) {
        long borrow = UMath.lt(lo, other.lo) ? 1L : 0L;
        if (UMath.lt(hi, other.hi) || (hi == other.hi && borrow != 0L)) {
            return null;
        }
        return fromBits(hi - other.hi - borrow, lo - other.lo);
    }

    private @Nullable U128 checkedMul(U128 other) {
        if (hi != 0L && other.hi != 0L) {
            return null;
        }
        @Unsigned long loProd = lo * other.lo;
        @Unsigned long mulHi = UMath.mulHigh(lo, other.lo);
        if (hi == 0L && other.hi == 0L) {
            return fromBits(mulHi, loProd);
        }
        @Unsigned long high = hi != 0L ? hi : other.hi;
        @Unsigned long multiplier = hi != 0L ? other.lo : lo;
        if (UMath.mulOverflows(high, multiplier)) {
            return null;
        }
        @Unsigned long cross = high * multiplier;
        @Unsigned long hiSum = mulHi + cross;
        if (UMath.lt(hiSum, mulHi)) {
            return null;
        }
        return fromBits(hiSum, loProd);
    }

    private static int compare128(long aHi, long aLo, long bHi, long bLo) {
        int cmp = UMath.compare(aHi, bHi);
        return cmp != 0 ? cmp : UMath.compare(aLo, bLo);
    }

    /**
     * Divides {@code (u1, u0)} by normalized {@code d >= 2^63} using precomputed reciprocal
     * {@code v = floor((2^128 - 1) / d) - 2^64} (Möller-Granlund 2010, Algorithm 4).
     * Requires {@code u1 < d} unsigned so that the quotient fits in one unsigned {@code long}.
     */
    private static long divideNormalized(long u1, long u0, long d, long v) {
        long pLo = u1 * v;
        long pHi = UMath.mulHigh(u1, v);
        long q0 = pLo + u0;
        long carry = UMath.lt(q0, pLo) ? 1L : 0L;
        long q1 = pHi + u1 + carry + 1L;
        long r = u0 - q1 * d;
        if (UMath.gt(r, q0)) {
            q1--;
            r += d;
        }
        if (UMath.ge(r, d)) {
            q1++;
        }
        return q1;
    }

    /**
     * Divides two limbs by one using two base-2^32 quotient digits. The unsigned high limb
     * must be less than the divisor so that the result fits in a {@code long}.
     */
    private static long divideToLong(long high, long low, long divisor) {
        int shift = Long.numberOfLeadingZeros(divisor);
        long normalized = divisor << shift;
        long upper = shift == 0 ? high : (high << shift) | (low >>> (64 - shift));
        long lower = low << shift;
        long next = lower >>> 32;

        long quotientHigh = quotientDigit(upper, next, normalized);
        long remainder = ((upper << 32) | next) - quotientHigh * normalized;
        long quotientLow = quotientDigit(remainder, lower & 0xFFFF_FFFFL, normalized);
        return (quotientHigh << 32) | quotientLow;
    }

    private static long quotientDigit(long upper, long next, long divisor) {
        final long base = 1L << 32;
        long divisorHigh = divisor >>> 32;
        long divisorLow = divisor & 0xFFFF_FFFFL;
        long estimate = UMath.div(upper, divisorHigh);
        long remainder = upper - estimate * divisorHigh;
        // Normalization bounds the estimate to at most two above the correct digit.
        while (estimate >= base || UMath.gt(estimate * divisorLow, (remainder << 32) | next)) {
            estimate--;
            remainder += divisorHigh;
            if (remainder >= base) {
                break;
            }
        }
        return estimate;
    }

    private U128 divideByLong(long divisor) {
        if (hi == 0L) {
            return fromBits(0L, UMath.div(lo, divisor));
        }
        long quotientHi = UMath.lt(hi, divisor) ? 0L : UMath.div(hi, divisor);
        long remainderHi = hi - quotientHi * divisor;
        return fromBits(quotientHi, divideToLong(remainderHi, lo, divisor));
    }

    private long remainderByLong(long divisor) {
        if (hi == 0L) {
            return UMath.rem(lo, divisor);
        }
        long remainderHi = UMath.lt(hi, divisor) ? hi : UMath.rem(hi, divisor);
        return lo - divideToLong(remainderHi, lo, divisor) * divisor;
    }

    /** Returns {@code floor(this / divisor)}. */
    public U128 div(U64 divisor) {
        return divideByLong(divisor.bits());
    }

    /** Returns {@code this mod divisor} as a single unsigned limb. */
    public U64 rem(U64 divisor) {
        return U64.fromBits(remainderByLong(divisor.bits()));
    }

    /** Returns {@code floor(this / other)}. */
    public U128 div(U128 other) {
        return other.hi == 0L ? divideByLong(other.lo) : divideWide(other, Division.QUOTIENT);
    }

    /** Returns {@code this mod other}. */
    public U128 rem(U128 other) {
        return other.hi == 0L ? fromBits(0L, remainderByLong(other.lo)) : divideWide(other, Division.REMAINDER);
    }

    /** Returns {@code ceil(this / other)}. */
    public U128 ceilDiv(U128 other) {
        if (other.hi != 0L) {
            return divideWide(other, Division.CEILING);
        }
        U128 quotient = divideByLong(other.lo);
        // The remainder fits in one limb, so comparing just the low product is sufficient.
        return quotient.lo * other.lo == lo ? quotient : quotient.add(ONE);
    }

    private enum Division {
        QUOTIENT,
        REMAINDER,
        CEILING
    }

    /** A two-limb divisor guarantees that the quotient fits in one unsigned long. */
    private U128 divideWide(U128 divisor, Division result) {
        if (lt(divisor)) {
            if (result == Division.REMAINDER) {
                return this;
            }
            return result == Division.CEILING && !isZero() ? ONE : ZERO;
        }

        // Divide half the dividend by the leading 64 normalized bits of the divisor.
        // The estimate is exact or one too high. Start one lower so the product always fits.
        int shift = Long.numberOfLeadingZeros(divisor.hi);
        long normalized = shift == 0 ? divisor.hi : (divisor.hi << shift) | (divisor.lo >>> (64 - shift));
        long halfLo = (lo >>> 1) | (hi << 63);
        long quotient = (divideToLong(hi >>> 1, halfLo, normalized) >>> (63 - shift)) - 1;
        long productLo = quotient * divisor.lo;
        long productHi = UMath.mulHigh(quotient, divisor.lo) + quotient * divisor.hi;
        long remainderLo = lo - productLo;
        long remainderHi = hi - productHi - (UMath.lt(lo, productLo) ? 1 : 0);
        if (compare128(remainderHi, remainderLo, divisor.hi, divisor.lo) >= 0) {
            quotient++;
            remainderHi -= divisor.hi + (UMath.lt(remainderLo, divisor.lo) ? 1 : 0);
            remainderLo -= divisor.lo;
        }
        if (result == Division.REMAINDER) {
            return fromBits(remainderHi, remainderLo);
        }
        if (result == Division.CEILING && (remainderHi | remainderLo) != 0L) {
            // Rounding up (2^128 - 1) / 2^64 carries into the high limb.
            return fromBits(quotient == -1L ? 1L : 0L, quotient + 1L);
        }
        return fromBits(0L, quotient);
    }

    /** Returns {@code floor(this / other)}, or empty if {@code other == 0}. */
    public Optional<U128> tryDiv(U128 other) {
        return other.isZero() ? Optional.empty() : Optional.of(div(other));
    }

    /** Returns {@code this mod other}, or empty if {@code other == 0}. */
    public Optional<U128> tryRem(U128 other) {
        return other.isZero() ? Optional.empty() : Optional.of(rem(other));
    }

    /** Tests whether this value is a multiple of {@code divisor}. Only zero is a multiple of zero. */
    public boolean isMultipleOf(U128 divisor) {
        return divisor.isZero() ? isZero() : rem(divisor).isZero();
    }

    /** Rounds up to the next multiple of {@code multiple}. */
    public U128 nextMultipleOf(U128 multiple) {
        U128 remainder = rem(multiple);
        return remainder.isZero() ? this : addExact(multiple.sub(remainder));
    }

    /** Rounds up to the next multiple of {@code multiple}, or empty on zero/overflow. */
    public Optional<U128> tryNextMultipleOf(U128 multiple) {
        if (multiple.isZero()) {
            return Optional.empty();
        }
        U128 remainder = rem(multiple);
        return remainder.isZero() ? Optional.of(this) : tryAdd(multiple.sub(remainder));
    }

    /** Returns the integer square root, rounded down. */
    public U128 sqrt() {
        if (hi == 0L) {
            return fromBits(0L, UMath.sqrt(lo));
        }
        if (hi == -1L) {
            return fromBits(0L, -1L);
        }
        // Seed with a 52-bit upper bound derived from Math.sqrt on the top 64 significant bits.
        int halfShift = Long.numberOfLeadingZeros(hi) >>> 1;
        int shift = halfShift << 1;
        long top = shift == 0 ? hi : (hi << shift) | (lo >>> (64 - shift));
        long scaled = (long) (Math.sqrt(UMath.toUnsignedDouble(top)) * 0x1.0p30);
        long est = scaled >= (1L << 62) ? -1L : (scaled << 2);
        long root = UMath.addSaturated(est, 1L << 12) >>> halfShift;
        // Newton steps descend to floor(sqrt(this)), which is at least hi.
        // When root == hi the quotient would no longer fit in one limb.
        while (UMath.gt(root, hi)) {
            long quotient = divideToLong(hi, lo, root);
            if (UMath.ge(quotient, root)) {
                break;
            }
            root = UMath.midpoint(root, quotient);
        }
        return fromBits(0L, root);
    }

    /** Returns {@code floor(log2(this))}, throwing {@link ArithmeticException} for zero. */
    public int log2() {
        return hi == 0L ? UMath.log2(lo) : Long.SIZE + UMath.log2(hi);
    }

    /** Returns {@code floor(log10(this))}, throwing {@link ArithmeticException} for zero. */
    public int log10() {
        if (isZero()) {
            throw new ArithmeticException("Logarithm of zero");
        }
        return decimalLength() - 1;
    }

    /** Returns {@code true} if this value is a power of two. */
    public boolean isPow2() {
        return (hi == 0L && UMath.isPow2(lo)) || (lo == 0L && UMath.isPow2(hi));
    }

    /** Returns the smallest power of two {@code >= this} ({@code 0 -> 1}). */
    public U128 nextPow2() {
        int exponent = nextPowerExponent();
        if (exponent == BITS) {
            throw new ArithmeticException("U128 nextPow2 overflow");
        }
        return ONE.shl(exponent);
    }

    /** Returns the smallest power of two {@code >= this}, or empty on overflow. */
    public Optional<U128> tryNextPow2() {
        return ONE.tryShl(nextPowerExponent());
    }

    private int nextPowerExponent() {
        if (isZero()) {
            return 0;
        }
        // The exponent is the bit length of this - 1.
        long upper = lo == 0L ? hi - 1L : hi;
        return upper == 0L ? Long.SIZE - Long.numberOfLeadingZeros(lo - 1L) : BITS - Long.numberOfLeadingZeros(upper);
    }

    /** Returns {@code true} if this value is {@code 0}. */
    public boolean isZero() {
        return hi == 0L && lo == 0L;
    }

    @Override
    public int compareTo(U128 other) {
        return compare128(hi, lo, other.hi, other.lo);
    }

    /** Returns {@code true} if {@code this < other}. */
    public boolean lt(U128 other) {
        return compareTo(other) < 0;
    }

    /** Returns {@code true} if {@code this <= other}. */
    public boolean le(U128 other) {
        return compareTo(other) <= 0;
    }

    /** Returns {@code true} if {@code this > other}. */
    public boolean gt(U128 other) {
        return compareTo(other) > 0;
    }

    /** Returns {@code true} if {@code this >= other}. */
    public boolean ge(U128 other) {
        return compareTo(other) >= 0;
    }

    /** Returns the smaller of {@code this} and {@code other}. */
    public U128 min(U128 other) {
        return le(other) ? this : other;
    }

    /** Returns the larger of {@code this} and {@code other}. */
    public U128 max(U128 other) {
        return ge(other) ? this : other;
    }

    /** Clamps this value into {@code [min, max]}. */
    public U128 clamp(U128 min, U128 max) {
        if (min.gt(max)) {
            throw new IllegalArgumentException("min (" + min + ") > max (" + max + ")");
        }
        return lt(min) ? min : (gt(max) ? max : this);
    }

    /** Returns {@code |this - other|}. */
    public U128 absDiff(U128 other) {
        return gt(other) ? sub(other) : other.sub(this);
    }

    /** Returns {@code this - other}, or empty if it does not fit in a signed {@code long}. */
    public OptionalLong trySignedDiff(U128 other) {
        boolean negative = lt(other);
        U128 magnitude = negative ? other.sub(this) : sub(other);
        long limit = negative ? Long.MIN_VALUE : Long.MAX_VALUE;
        if (magnitude.hi != 0L || UMath.gt(magnitude.lo, limit)) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(negative ? -magnitude.lo : magnitude.lo);
    }

    /** Returns {@code floor((this + other) / 2)} without overflow. */
    public U128 midpoint(U128 other) {
        return xor(other).shr(1).add(and(other));
    }

    /** Returns bitwise AND. */
    public U128 and(U128 other) {
        return fromBits(hi & other.hi, lo & other.lo);
    }

    /** Returns bitwise OR. */
    public U128 or(U128 other) {
        return fromBits(hi | other.hi, lo | other.lo);
    }

    /** Returns bitwise XOR. */
    public U128 xor(U128 other) {
        return fromBits(hi ^ other.hi, lo ^ other.lo);
    }

    /** Returns bitwise complement. */
    public U128 not() {
        return fromBits(~hi, ~lo);
    }

    /** Shifts left by {@code distance & 127} bits. */
    public U128 shl(int distance) {
        int d = distance & 127;
        if (d == 0) {
            return this;
        }
        if (d < 64) {
            return fromBits((hi << d) | (lo >>> (64 - d)), lo << d);
        }
        return fromBits(lo << (d - 64), 0L);
    }

    /** Shifts right logically by {@code distance & 127} bits. */
    public U128 shr(int distance) {
        int d = distance & 127;
        if (d == 0) {
            return this;
        }
        if (d < 64) {
            return fromBits(hi >>> d, (lo >>> d) | (hi << (64 - d)));
        }
        return fromBits(0L, hi >>> (d - 64));
    }

    /** Shifts left by {@code distance}, returning empty if outside {@code [0, 127]}. */
    public Optional<U128> tryShl(int distance) {
        return (distance < 0 || distance >= BITS) ? Optional.empty() : Optional.of(shl(distance));
    }

    /** Shifts right logically by {@code distance}, returning empty if outside {@code [0, 127]}. */
    public Optional<U128> tryShr(int distance) {
        return (distance < 0 || distance >= BITS) ? Optional.empty() : Optional.of(shr(distance));
    }

    /** Returns the number of leading zero bits. */
    public int leadingZeros() {
        return hi == 0L ? 64 + Long.numberOfLeadingZeros(lo) : Long.numberOfLeadingZeros(hi);
    }

    /** Returns the number of trailing zero bits ({@code 128} for 0). */
    public int trailingZeros() {
        return lo == 0L ? 64 + Long.numberOfTrailingZeros(hi) : Long.numberOfTrailingZeros(lo);
    }

    /** Returns the population count. */
    public int bitCount() {
        return Long.bitCount(hi) + Long.bitCount(lo);
    }

    /** Rotates left by {@code distance & 127} bits. */
    public U128 rotateLeft(int distance) {
        int shift = distance & 63;
        boolean swap = (distance & 64) != 0;
        if (shift == 0) {
            return swap ? fromBits(lo, hi) : this;
        }
        long high = (hi << shift) | (lo >>> (64 - shift));
        long low = (lo << shift) | (hi >>> (64 - shift));
        return swap ? fromBits(low, high) : fromBits(high, low);
    }

    /** Rotates right by {@code distance & 127} bits. */
    public U128 rotateRight(int distance) {
        return rotateLeft(-distance);
    }

    /** Reverses byte order. */
    public U128 reverseBytes() {
        return fromBits(Long.reverseBytes(lo), Long.reverseBytes(hi));
    }

    /** Reverses bit order. */
    public U128 reverseBits() {
        return fromBits(Long.reverse(lo), Long.reverse(hi));
    }

    /** Returns the number of ASCII decimal digits required to format this {@code U128}. */
    public int decimalLength() {
        if (hi == 0L) {
            return UMath.decimalLength(lo);
        }
        if (hi < 0L) {
            return MAX_DECIMAL_DIGITS;
        }
        int exponent = (BITS - 1) - Long.numberOfLeadingZeros(hi);
        int digits = 1 + ((exponent * 1233) >>> 12);
        return compare128(hi, lo, POW10_HI[digits], POW10_LO[digits]) >= 0 ? digits + 1 : digits;
    }

    /** Writes ASCII decimal digits to {@code dst[off..]} and returns bytes written. */
    public int writeDecAscii(byte[] dst, int off) {
        if (hi == 0L) {
            return UMath.writeDecAscii(dst, off, lo);
        }
        if (UMath.lt(hi, TEN_POW_19)) {
            long head = divideNormalized(hi, lo, TEN_POW_19, V_TEN_POW_19);
            int headLength = UMath.decimalLength(head);
            UMath.checkBounds(dst.length, off, headLength + DECIMAL_GROUP_DIGITS);
            UText.writeDecimalDigits(dst, off, head, headLength);
            UText.writeDecimalDigits(dst, off + headLength, lo - head * TEN_POW_19, DECIMAL_GROUP_DIGITS);
            return headLength + DECIMAL_GROUP_DIGITS;
        }

        // The high limb of the quotient is exactly one. The full value has 39 digits.
        UMath.checkBounds(dst.length, off, MAX_DECIMAL_DIGITS);
        long quotientLo = divideNormalized(hi - TEN_POW_19, lo, TEN_POW_19, V_TEN_POW_19);
        long low19 = lo - quotientLo * TEN_POW_19;
        int head;
        long mid19;
        if (UMath.ge(quotientLo, THREE_E19_MINUS_2_64)) {
            head = 3;
            mid19 = quotientLo - THREE_E19_MINUS_2_64;
        } else if (UMath.ge(quotientLo, TWO_E19_MINUS_2_64)) {
            head = 2;
            mid19 = quotientLo - TWO_E19_MINUS_2_64;
        } else {
            head = 1;
            mid19 = quotientLo - TEN_POW_19;
        }
        dst[off] = (byte) ('0' + head);
        UText.writeDecimalDigits(dst, off + 1, mid19, DECIMAL_GROUP_DIGITS);
        UText.writeDecimalDigits(dst, off + 1 + DECIMAL_GROUP_DIGITS, low19, DECIMAL_GROUP_DIGITS);
        return MAX_DECIMAL_DIGITS;
    }

    /** Formats as a decimal integer. */
    @Override
    public String toString() {
        if (hi == 0L) {
            return UMath.toUnsignedString(lo);
        }
        byte[] buf = new byte[MAX_DECIMAL_DIGITS];
        int len = writeDecAscii(buf, 0);
        return new String(buf, 0, len, StandardCharsets.ISO_8859_1);
    }

    /** Formats in {@code radix} ({@code 2..36}), defaulting to decimal for other values. */
    public String toString(int radix) {
        if (radix == 10 || radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) {
            return toString();
        }
        if (radix == 16) {
            return toHexString();
        }
        if (radix == 2) {
            return toBinaryString();
        }
        boolean powerOfTwo = UMath.isPow2(radix);
        if (hi == 0L) {
            if (lo == 0L) {
                return "0";
            }
            if (radix == 8) {
                return Long.toOctalString(lo);
            }
            if (lo > 0L && !powerOfTwo) {
                return Long.toString(lo, radix);
            }
        }

        int bitsPerDigit = Integer.SIZE - 1 - Integer.numberOfLeadingZeros(radix);
        byte[] buf = new byte[(BITS - leadingZeros() + bitsPerDigit - 1) / bitsPerDigit];
        int pos = buf.length;
        long high = hi;
        long low = lo;
        if (powerOfTwo) {
            int mask = radix - 1;
            while (pos > 0) {
                buf[--pos] = UText.digit((int) low & mask);
                low = (low >>> bitsPerDigit) | (high << (64 - bitsPerDigit));
                high >>>= bitsPerDigit;
            }
        } else {
            long base = Radix.BASE[radix];
            int shift = Radix.SHIFT[radix];
            long normalized = Radix.NORMALIZED[radix];
            long reciprocal = Radix.RECIPROCAL[radix];
            int groupDigits = Radix.DIGITS[radix];
            while (high != 0L) {
                long quotientHi = UMath.lt(high, base) ? 0L : UMath.div(high, base);
                long remHi = high - quotientHi * base;
                long u1 = shift == 0 ? remHi : (remHi << shift) | (low >>> (64 - shift));
                long u0 = low << shift;
                long quotientLo = divideNormalized(u1, u0, normalized, reciprocal);
                pos = writeGroup(buf, pos, low - quotientLo * base, radix, groupDigits);
                high = quotientHi;
                low = quotientLo;
            }
            pos = writeGroup(buf, pos, low, radix, 1);
        }
        return new String(buf, pos, buf.length - pos, StandardCharsets.ISO_8859_1);
    }

    private static int writeGroup(byte[] buf, int pos, long value, int radix, int minDigits) {
        int limit = pos - minDigits;
        do {
            long quotient = UMath.div(value, radix);
            buf[--pos] = UText.digit((int) (value - quotient * radix));
            value = quotient;
        } while (value != 0L || pos > limit);
        return pos;
    }

    private String toBinaryString() {
        if (hi == 0L) {
            return Long.toBinaryString(lo);
        }
        int digits = BITS - Long.numberOfLeadingZeros(hi);
        // Round up to whole groups of eight and omit the high limb's padding in the string.
        int highDigits = (digits - Long.SIZE + 7) & ~7;
        byte[] buf = new byte[highDigits + Long.SIZE];
        UText.writeBinaryDigits(buf, 0, hi, highDigits);
        UText.writeBinaryDigits(buf, highDigits, lo, Long.SIZE);
        return new String(buf, buf.length - digits, digits, StandardCharsets.ISO_8859_1);
    }

    private String toHexString() {
        if (hi == 0L) {
            return Long.toHexString(lo);
        }
        int digits = 32 - Long.numberOfLeadingZeros(hi) / 4;
        // Write whole eight-digit groups and skip the padding when constructing the string.
        int highDigits = digits <= 24 ? 8 : 16;
        byte[] buf = new byte[highDigits + 16];
        UText.writeHexDigits(buf, 0, hi, highDigits);
        UText.writeHexDigits(buf, highDigits, lo, 16);
        return new String(buf, buf.length - digits, digits, StandardCharsets.ISO_8859_1);
    }

    /** Formats as 32 lowercase hexadecimal digits. */
    public String toFixedHex() {
        byte[] buf = new byte[32];
        writeHexAscii(buf, 0);
        return new String(buf, StandardCharsets.ISO_8859_1);
    }

    /** Writes 32 lowercase ASCII hexadecimal digits and returns the number of bytes written. */
    public int writeHexAscii(byte[] dst, int off) {
        UMath.checkBounds(dst.length, off, 32);
        UText.writeHexDigits(dst, off, hi, 16);
        UText.writeHexDigits(dst, off + 16, lo, 16);
        return 32;
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (!(obj instanceof U128)) {
            return false;
        }
        U128 other = (U128) obj;
        return hi == other.hi && lo == other.lo;
    }

    @Override
    public int hashCode() {
        return 31 * Long.hashCode(hi) + Long.hashCode(lo);
    }
}
