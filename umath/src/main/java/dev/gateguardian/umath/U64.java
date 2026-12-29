// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import dev.gateguardian.umath.annotation.Unsigned;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import org.jspecify.annotations.Nullable;

/**
 * An immutable unsigned 64-bit integer in {@code [0, 2^64 - 1]}.
 *
 * <p>This class is value-based. Compare instances with {@link #equals(Object)}.
 */
public final class U64 implements Comparable<U64> {
    public static final int BITS = Long.SIZE;
    public static final int BYTES = Long.BYTES;

    private static final U64[] CACHE = new U64[256];

    static {
        for (int i = 0; i < CACHE.length; i++) {
            CACHE[i] = new U64(i);
        }
    }

    public static final U64 ZERO = CACHE[0];
    public static final U64 ONE = CACHE[1];
    public static final U64 MAX = new U64(-1L);

    private final long bits;

    private U64(long bits) {
        this.bits = bits;
    }

    /** Wraps raw 64-bit two's-complement bits as a {@code U64}. */
    public static U64 fromBits(@Unsigned long bits) {
        if ((bits & ~0xFFL) == 0L) {
            return CACHE[(int) bits];
        }
        return bits == -1L ? MAX : new U64(bits);
    }

    /**
     * Constructs a {@code U64} from a non-negative signed {@code long} ({@code 0..Long.MAX_VALUE}).
     * For values {@code >= 2^63}, use {@link #fromBits(long)} or {@link #parse(CharSequence)}.
     *
     * @throws IllegalArgumentException if {@code value < 0}
     */
    public static U64 of(long value) {
        if (value < 0L) {
            throw new IllegalArgumentException("Negative value for U64.of: " + value);
        }
        return fromBits(value);
    }

    /** Returns a {@code U64} if {@code value >= 0}, otherwise empty. */
    public static Optional<U64> tryOf(long value) {
        return value < 0L ? Optional.empty() : Optional.of(fromBits(value));
    }

    /** Returns {@link #ZERO} if {@code value < 0}, otherwise {@link #fromBits(long)}. */
    public static U64 saturatingOf(long value) {
        return value <= 0L ? ZERO : fromBits(value);
    }

    /** Reads a big-endian {@code U64} from {@code buf} at {@code off}. */
    public static U64 readBE(byte[] buf, int off) {
        return fromBits(UMath.readU64BE(buf, off));
    }

    /** Reads a little-endian {@code U64} from {@code buf} at {@code off}. */
    public static U64 readLE(byte[] buf, int off) {
        return fromBits(UMath.readU64LE(buf, off));
    }

    /** Reads a big-endian {@code U64} from {@code buf} at absolute offset {@code off}. */
    public static U64 readBE(ByteBuffer buf, int off) {
        return fromBits(UMath.readU64BE(buf, off));
    }

    /** Reads a little-endian {@code U64} from {@code buf} at absolute offset {@code off}. */
    public static U64 readLE(ByteBuffer buf, int off) {
        return fromBits(UMath.readU64LE(buf, off));
    }

    /** Parses a decimal {@code U64}. */
    public static U64 parse(CharSequence s) {
        return fromBits(UMath.parseU64(s));
    }

    /** Parses a {@code U64} in {@code radix}. */
    public static U64 parse(CharSequence s, int radix) {
        return fromBits(UMath.parseU64(s, radix));
    }

    /** Parses a {@code U64} from {@code s[begin..end)} in {@code radix}. */
    public static U64 parse(CharSequence s, int begin, int end, int radix) {
        return fromBits(UMath.parseU64(s, begin, end, radix));
    }

    /** Attempts to parse a decimal {@code U64}, returning empty on invalid input. */
    public static Optional<U64> tryParse(CharSequence s) {
        return tryParse(s, 10);
    }

    /** Attempts to parse a {@code U64} in {@code radix}, returning empty on invalid input. */
    public static Optional<U64> tryParse(CharSequence s, int radix) {
        try {
            return Optional.of(parse(s, radix));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Writes this {@code U64} in big-endian byte order to {@code dst[off..off+8)}. */
    public void writeBE(byte[] dst, int off) {
        UMath.writeU64BE(dst, off, bits);
    }

    /** Writes this {@code U64} in little-endian byte order to {@code dst[off..off+8)}. */
    public void writeLE(byte[] dst, int off) {
        UMath.writeU64LE(dst, off, bits);
    }

    /** Writes this {@code U64} in big-endian byte order at absolute offset {@code off}. */
    public void writeBE(ByteBuffer dst, int off) {
        UMath.writeU64BE(dst, off, bits);
    }

    /** Writes this {@code U64} in little-endian byte order at absolute offset {@code off}. */
    public void writeLE(ByteBuffer dst, int off) {
        UMath.writeU64LE(dst, off, bits);
    }

    /** Returns the raw 64-bit two's-complement representation. */
    public @Unsigned long bits() {
        return bits;
    }

    /** Losslessly widens to {@link U128}. */
    public U128 toU128() {
        return U128.fromBits(0L, bits);
    }

    /** Explicitly truncates to the low 8 bits as {@link U8}. */
    public U8 truncateToU8() {
        return U8.fromBits((byte) bits);
    }

    /** Explicitly truncates to the low 16 bits as {@link U16}. */
    public U16 truncateToU16() {
        return U16.fromBits((short) bits);
    }

    /** Explicitly truncates to the low 32 bits as {@link U32}. */
    public U32 truncateToU32() {
        return U32.fromBits((int) bits);
    }

    /** Safely narrows to {@link U8} if {@code <= 255}, otherwise empty. */
    public Optional<U8> tryToU8() {
        return (bits & ~0xFFL) != 0L ? Optional.empty() : Optional.of(truncateToU8());
    }

    /** Safely narrows to {@link U16} if {@code <= 65535}, otherwise empty. */
    public Optional<U16> tryToU16() {
        return (bits & ~0xFFFFL) != 0L ? Optional.empty() : Optional.of(truncateToU16());
    }

    /** Safely narrows to {@link U32} if {@code <= 0xFFFF_FFFFL}, otherwise empty. */
    public Optional<U32> tryToU32() {
        return (bits & ~0xFFFF_FFFFL) != 0L ? Optional.empty() : Optional.of(truncateToU32());
    }

    /** Converts to signed {@code byte} if in {@code [0, 127]}, otherwise empty. */
    public Optional<Byte> tryToByte() {
        return UMath.gt(bits, Byte.MAX_VALUE) ? Optional.empty() : Optional.of((byte) bits);
    }

    /** Converts to signed {@code short} if in {@code [0, 32767]}, otherwise empty. */
    public Optional<Short> tryToShort() {
        return UMath.gt(bits, Short.MAX_VALUE) ? Optional.empty() : Optional.of((short) bits);
    }

    /** Converts to signed {@code int} if in {@code [0, Integer.MAX_VALUE]}, otherwise empty. */
    public OptionalInt tryToInt() {
        return UMath.gt(bits, Integer.MAX_VALUE) ? OptionalInt.empty() : OptionalInt.of((int) bits);
    }

    /** Converts to signed {@code long} if in {@code [0, Long.MAX_VALUE]}, otherwise empty. */
    public OptionalLong tryToLong() {
        return bits >= 0L ? OptionalLong.of(bits) : OptionalLong.empty();
    }

    /** Returns {@code (this + other) mod 2^64}. */
    public U64 wrappingAdd(U64 other) {
        return fromBits(UMath.wrappingAdd(bits, other.bits));
    }

    /** Returns {@code (this - other) mod 2^64}. */
    public U64 wrappingSub(U64 other) {
        return fromBits(UMath.wrappingSub(bits, other.bits));
    }

    /** Returns {@code (this * other) mod 2^64}. */
    public U64 wrappingMul(U64 other) {
        return fromBits(UMath.wrappingMul(bits, other.bits));
    }

    /** Returns {@code min(this + other, 2^64 - 1)}. */
    public U64 saturatingAdd(U64 other) {
        return fromBits(UMath.saturatingAdd(bits, other.bits));
    }

    /** Adds a signed offset, clamping the result to {@code [ZERO, MAX]}. */
    public U64 saturatingAddSigned(long delta) {
        return fromBits(UMath.saturatingAddSigned(bits, delta));
    }

    /** Returns {@code max(this - other, 0)}. */
    public U64 saturatingSub(U64 other) {
        return fromBits(UMath.saturatingSub(bits, other.bits));
    }

    /** Returns {@code min(this * other, 2^64 - 1)}. */
    public U64 saturatingMul(U64 other) {
        return fromBits(UMath.saturatingMul(bits, other.bits));
    }

    /** Returns {@code this + other}, throwing {@link ArithmeticException} on overflow. */
    public U64 strictAdd(U64 other) {
        return fromBits(UMath.strictAdd(bits, other.bits));
    }

    /** Returns {@code this - other}, throwing {@link ArithmeticException} on underflow. */
    public U64 strictSub(U64 other) {
        return fromBits(UMath.strictSub(bits, other.bits));
    }

    /** Returns {@code this * other}, throwing {@link ArithmeticException} on overflow. */
    public U64 strictMul(U64 other) {
        return fromBits(UMath.strictMul(bits, other.bits));
    }

    /** Returns {@code this + other}, or empty on overflow. */
    public Optional<U64> tryAdd(U64 other) {
        return UMath.willAddOverflow(bits, other.bits) ? Optional.empty() : Optional.of(wrappingAdd(other));
    }

    /** Adds a signed offset, or returns empty if the result is outside {@code [ZERO, MAX]}. */
    public Optional<U64> tryAddSigned(long delta) {
        return delta < 0L ? trySub(fromBits(-delta)) : tryAdd(fromBits(delta));
    }

    /** Returns {@code this - other}, or empty on underflow. */
    public Optional<U64> trySub(U64 other) {
        return UMath.willSubUnderflow(bits, other.bits) ? Optional.empty() : Optional.of(wrappingSub(other));
    }

    /** Returns {@code this * other}, or empty on overflow. */
    public Optional<U64> tryMul(U64 other) {
        return UMath.willMulOverflow(bits, other.bits) ? Optional.empty() : Optional.of(wrappingMul(other));
    }

    /** Returns the full 128-bit unsigned product as {@link U128}. */
    public U128 wideningMul(U64 other) {
        return UMath.wideningMul(bits, other.bits);
    }

    /** Returns {@code floor(this / other)}. */
    public U64 div(U64 other) {
        return fromBits(UMath.div(bits, other.bits));
    }

    /** Returns {@code this mod other}. */
    public U64 rem(U64 other) {
        return fromBits(UMath.rem(bits, other.bits));
    }

    /** Returns {@code ceil(this / other)}. */
    public U64 divCeil(U64 other) {
        return fromBits(UMath.divCeil(bits, other.bits));
    }

    /** Returns {@code floor(this / other)}, or empty if {@code other == 0}. */
    public Optional<U64> tryDiv(U64 other) {
        return other.isZero() ? Optional.empty() : Optional.of(div(other));
    }

    /** Returns {@code this mod other}, or empty if {@code other == 0}. */
    public Optional<U64> tryRem(U64 other) {
        return other.isZero() ? Optional.empty() : Optional.of(rem(other));
    }

    /** Tests whether this value is a multiple of {@code divisor}. Only zero is a multiple of zero. */
    public boolean isMultipleOf(U64 divisor) {
        return UMath.isMultipleOf(bits, divisor.bits);
    }

    /** Rounds up to the next multiple of {@code multiple}. */
    public U64 nextMultipleOf(U64 multiple) {
        return fromBits(UMath.nextMultipleOf(bits, multiple.bits));
    }

    /** Rounds up to the next multiple of {@code multiple}, or empty on zero/overflow. */
    public Optional<U64> tryNextMultipleOf(U64 multiple) {
        if (multiple.isZero()) {
            return Optional.empty();
        }
        U64 remainder = rem(multiple);
        return remainder.isZero() ? Optional.of(this) : tryAdd(multiple.wrappingSub(remainder));
    }

    /** Returns the integer square root, rounded down. */
    public U64 isqrt() {
        return fromBits(UMath.isqrt(bits));
    }

    /** Returns {@code floor(log2(this))}, throwing {@link ArithmeticException} for zero. */
    public int ilog2() {
        return UMath.ilog2(bits);
    }

    /** Returns {@code floor(log10(this))}, throwing {@link ArithmeticException} for zero. */
    public int ilog10() {
        return UMath.ilog10(bits);
    }

    /** Returns {@code true} if this value is a power of two. */
    public boolean isPowerOfTwo() {
        return UMath.isPowerOfTwo(bits);
    }

    /** Returns the smallest power of two {@code >= this} ({@code 0 -> 1}). */
    public U64 nextPowerOfTwo() {
        return fromBits(UMath.nextPowerOfTwo(bits));
    }

    /** Returns the smallest power of two {@code >= this}, or empty on overflow. */
    public Optional<U64> tryNextPowerOfTwo() {
        return UMath.gt(bits, Long.MIN_VALUE) ? Optional.empty() : Optional.of(nextPowerOfTwo());
    }

    /** Returns {@code true} if this value is {@code 0}. */
    public boolean isZero() {
        return bits == 0L;
    }

    @Override
    public int compareTo(U64 other) {
        return UMath.compare(bits, other.bits);
    }

    /** Returns {@code true} if {@code this < other}. */
    public boolean lt(U64 other) {
        return UMath.lt(bits, other.bits);
    }

    /** Returns {@code true} if {@code this <= other}. */
    public boolean le(U64 other) {
        return UMath.le(bits, other.bits);
    }

    /** Returns {@code true} if {@code this > other}. */
    public boolean gt(U64 other) {
        return UMath.gt(bits, other.bits);
    }

    /** Returns {@code true} if {@code this >= other}. */
    public boolean ge(U64 other) {
        return UMath.ge(bits, other.bits);
    }

    /** Returns the smaller of {@code this} and {@code other}. */
    public U64 min(U64 other) {
        return le(other) ? this : other;
    }

    /** Returns the larger of {@code this} and {@code other}. */
    public U64 max(U64 other) {
        return ge(other) ? this : other;
    }

    /** Clamps this value into {@code [min, max]}. */
    public U64 clamp(U64 min, U64 max) {
        return fromBits(UMath.clamp(bits, min.bits, max.bits));
    }

    /** Returns {@code |this - other|}. */
    public U64 absDiff(U64 other) {
        return fromBits(UMath.absDiff(bits, other.bits));
    }

    /** Returns {@code this - other}, or empty if it does not fit in a signed {@code long}. */
    public OptionalLong trySignedDiff(U64 other) {
        long diff = bits - other.bits;
        // The wrapped difference fits exactly when its sign agrees with the unsigned order.
        return (diff < 0L) == lt(other) ? OptionalLong.of(diff) : OptionalLong.empty();
    }

    /** Returns {@code floor((this + other) / 2)} without overflow. */
    public U64 midpoint(U64 other) {
        return fromBits(UMath.midpoint(bits, other.bits));
    }

    /** Returns bitwise AND. */
    public U64 and(U64 other) {
        return fromBits(bits & other.bits);
    }

    /** Returns bitwise OR. */
    public U64 or(U64 other) {
        return fromBits(bits | other.bits);
    }

    /** Returns bitwise XOR. */
    public U64 xor(U64 other) {
        return fromBits(bits ^ other.bits);
    }

    /** Returns bitwise complement. */
    public U64 not() {
        return fromBits(~bits);
    }

    /** Shifts left by {@code distance & 63} bits. */
    public U64 shl(int distance) {
        return fromBits(bits << distance);
    }

    /** Shifts right logically by {@code distance & 63} bits. */
    public U64 shr(int distance) {
        return fromBits(bits >>> distance);
    }

    /** Shifts left by {@code distance}, returning empty if outside {@code [0, 63]}. */
    public Optional<U64> tryShl(int distance) {
        return (distance < 0 || distance >= BITS) ? Optional.empty() : Optional.of(shl(distance));
    }

    /** Shifts right logically by {@code distance}, returning empty if outside {@code [0, 63]}. */
    public Optional<U64> tryShr(int distance) {
        return (distance < 0 || distance >= BITS) ? Optional.empty() : Optional.of(shr(distance));
    }

    /** Returns the number of leading zero bits. */
    public int leadingZeros() {
        return UMath.leadingZeros(bits);
    }

    /** Returns the number of trailing zero bits ({@code 64} for 0). */
    public int trailingZeros() {
        return UMath.trailingZeros(bits);
    }

    /** Returns the population count. */
    public int countOnes() {
        return UMath.countOnes(bits);
    }

    /** Rotates left by {@code distance} bits. */
    public U64 rotateLeft(int distance) {
        return fromBits(UMath.rotateLeft(bits, distance));
    }

    /** Rotates right by {@code distance} bits. */
    public U64 rotateRight(int distance) {
        return fromBits(UMath.rotateRight(bits, distance));
    }

    /** Reverses byte order. */
    public U64 reverseBytes() {
        return fromBits(UMath.reverseBytes(bits));
    }

    /** Reverses bit order. */
    public U64 reverseBits() {
        return fromBits(UMath.reverseBits(bits));
    }

    @Override
    public String toString() {
        return UMath.toUnsignedString(bits);
    }

    /** Formats in {@code radix}. */
    public String toString(int radix) {
        return UMath.toUnsignedString(bits, radix);
    }

    /** Formats as 16 lowercase hexadecimal digits. */
    public String toFixedHex() {
        return UMath.toFixedHex(bits);
    }

    /** Returns the number of ASCII decimal digits required to format this value. */
    public int decimalLength() {
        return UMath.decimalLength(bits);
    }

    /** Writes ASCII decimal digits to {@code dst[off..]} and returns bytes written. */
    public int writeAscii(byte[] dst, int off) {
        return UMath.writeAscii(dst, off, bits);
    }

    /** Writes 16 lowercase ASCII hexadecimal digits and returns the number of bytes written. */
    public int writeFixedHexAscii(byte[] dst, int off) {
        return UMath.writeFixedHexAscii(dst, off, bits);
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        return obj instanceof U64 && bits == ((U64) obj).bits;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(bits);
    }
}
