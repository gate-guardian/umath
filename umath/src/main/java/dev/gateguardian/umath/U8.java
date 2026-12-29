// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import dev.gateguardian.umath.annotation.Unsigned;
import java.util.Optional;
import java.util.OptionalInt;
import org.jspecify.annotations.Nullable;

/**
 * An immutable unsigned 8-bit integer in {@code [0, 2^8 - 1]}.
 *
 * <p>This class is value-based. Compare instances with {@link #equals(Object)}.
 */
public final class U8 implements Comparable<U8> {
    public static final int BITS = Byte.SIZE;
    public static final int BYTES = Byte.BYTES;

    private static final U8[] CACHE = new U8[256];

    static {
        for (int i = 0; i < CACHE.length; i++) {
            CACHE[i] = new U8((byte) i);
        }
    }

    public static final U8 ZERO = CACHE[0];
    public static final U8 ONE = CACHE[1];
    public static final U8 MAX = CACHE[255];

    private final byte bits;

    private U8(byte bits) {
        this.bits = bits;
    }

    /** Wraps raw two's-complement bits as a {@code U8}. */
    public static U8 fromBits(@Unsigned byte bits) {
        return CACHE[bits & 0xFF];
    }

    /**
     * Constructs a {@code U8} from an exact {@code long} in {@code [0, 255]}.
     *
     * @throws IllegalArgumentException if {@code value} is out of range
     */
    public static U8 of(long value) {
        if (value < 0L || value > 0xFFL) {
            throw new IllegalArgumentException("Value out of range for U8: " + value);
        }
        return CACHE[(int) value];
    }

    /** Returns a {@code U8} if {@code value} is in {@code [0, 255]}, otherwise empty. */
    public static Optional<U8> tryOf(long value) {
        return (value < 0L || value > 0xFFL) ? Optional.empty() : Optional.of(CACHE[(int) value]);
    }

    /** Clamps {@code value} into {@code [0, 255]} and returns the resulting {@code U8}. */
    public static U8 saturatingOf(long value) {
        if (value <= 0L) {
            return ZERO;
        }
        if (value >= 0xFFL) {
            return MAX;
        }
        return CACHE[(int) value];
    }

    /** Parses a decimal {@code U8}. */
    public static U8 parse(CharSequence s) {
        return fromBits(UMath.parseU8(s));
    }

    /** Parses a {@code U8} in {@code radix}. */
    public static U8 parse(CharSequence s, int radix) {
        return fromBits(UMath.parseU8(s, radix));
    }

    /** Parses a {@code U8} from {@code s[begin..end)} in {@code radix}. */
    public static U8 parse(CharSequence s, int begin, int end, int radix) {
        return fromBits(UMath.parseU8(s, begin, end, radix));
    }

    /** Attempts to parse a decimal {@code U8}, returning empty on invalid input. */
    public static Optional<U8> tryParse(CharSequence s) {
        return tryParse(s, 10);
    }

    /** Attempts to parse a {@code U8} in {@code radix}, returning empty on invalid input. */
    public static Optional<U8> tryParse(CharSequence s, int radix) {
        try {
            return Optional.of(parse(s, radix));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Returns the raw 8-bit two's-complement representation. */
    public @Unsigned byte bits() {
        return bits;
    }

    /** Zero-extends to a non-negative {@code short} in {@code [0, 255]}. */
    public short toShort() {
        return (short) toInt();
    }

    /** Zero-extends to a non-negative {@code int} in {@code [0, 255]}. */
    public int toInt() {
        return UMath.toUnsignedInt(bits);
    }

    /** Zero-extends to a non-negative {@code long} in {@code [0, 255]}. */
    public long toLong() {
        return UMath.toUnsignedLong(bits);
    }

    /** Losslessly widens to {@link U16}. */
    public U16 toU16() {
        return U16.fromBits(toShort());
    }

    /** Losslessly widens to {@link U32}. */
    public U32 toU32() {
        return U32.fromBits(toInt());
    }

    /** Losslessly widens to {@link U64}. */
    public U64 toU64() {
        return U64.fromBits(toLong());
    }

    /** Losslessly widens to {@link U128}. */
    public U128 toU128() {
        return U128.fromBits(0L, toLong());
    }

    /** Converts to signed {@code byte} if in {@code [0, 127]}, otherwise empty. */
    public Optional<Byte> tryToByte() {
        return bits >= 0 ? Optional.of(bits) : Optional.empty();
    }

    /** Returns {@code (this + other) mod 2^8}. */
    public U8 wrappingAdd(U8 other) {
        return fromBits(UMath.wrappingAdd(bits, other.bits));
    }

    /** Returns {@code (this - other) mod 2^8}. */
    public U8 wrappingSub(U8 other) {
        return fromBits(UMath.wrappingSub(bits, other.bits));
    }

    /** Returns {@code (this * other) mod 2^8}. */
    public U8 wrappingMul(U8 other) {
        return fromBits(UMath.wrappingMul(bits, other.bits));
    }

    /** Returns {@code min(this + other, 255)}. */
    public U8 saturatingAdd(U8 other) {
        return fromBits(UMath.saturatingAdd(bits, other.bits));
    }

    /** Adds a signed offset, clamping the result to {@code [ZERO, MAX]}. */
    public U8 saturatingAddSigned(int delta) {
        return fromBits(UMath.saturatingAddSigned(bits, delta));
    }

    /** Returns {@code max(this - other, 0)}. */
    public U8 saturatingSub(U8 other) {
        return fromBits(UMath.saturatingSub(bits, other.bits));
    }

    /** Returns {@code min(this * other, 255)}. */
    public U8 saturatingMul(U8 other) {
        return fromBits(UMath.saturatingMul(bits, other.bits));
    }

    /** Returns {@code this + other}, throwing {@link ArithmeticException} on overflow. */
    public U8 strictAdd(U8 other) {
        return fromBits(UMath.strictAdd(bits, other.bits));
    }

    /** Returns {@code this - other}, throwing {@link ArithmeticException} on underflow. */
    public U8 strictSub(U8 other) {
        return fromBits(UMath.strictSub(bits, other.bits));
    }

    /** Returns {@code this * other}, throwing {@link ArithmeticException} on overflow. */
    public U8 strictMul(U8 other) {
        return fromBits(UMath.strictMul(bits, other.bits));
    }

    /** Returns {@code this + other}, or empty on overflow. */
    public Optional<U8> tryAdd(U8 other) {
        return UMath.willAddOverflow(bits, other.bits) ? Optional.empty() : Optional.of(wrappingAdd(other));
    }

    /** Adds a signed offset, or returns empty if the result is outside {@code [ZERO, MAX]}. */
    public Optional<U8> tryAddSigned(int delta) {
        return tryOf(toLong() + delta);
    }

    /** Returns {@code this - other}, or empty on underflow. */
    public Optional<U8> trySub(U8 other) {
        return UMath.willSubUnderflow(bits, other.bits) ? Optional.empty() : Optional.of(wrappingSub(other));
    }

    /** Returns {@code this * other}, or empty on overflow. */
    public Optional<U8> tryMul(U8 other) {
        return UMath.willMulOverflow(bits, other.bits) ? Optional.empty() : Optional.of(wrappingMul(other));
    }

    /** Returns the full 16-bit unsigned product as {@link U16}. */
    public U16 wideningMul(U8 other) {
        return U16.fromBits(UMath.wideningMul(bits, other.bits));
    }

    /** Returns {@code floor(this / other)}. */
    public U8 div(U8 other) {
        return fromBits(UMath.div(bits, other.bits));
    }

    /** Returns {@code this mod other}. */
    public U8 rem(U8 other) {
        return fromBits(UMath.rem(bits, other.bits));
    }

    /** Returns {@code ceil(this / other)}. */
    public U8 divCeil(U8 other) {
        return fromBits(UMath.divCeil(bits, other.bits));
    }

    /** Returns {@code floor(this / other)}, or empty if {@code other == 0}. */
    public Optional<U8> tryDiv(U8 other) {
        return other.isZero() ? Optional.empty() : Optional.of(div(other));
    }

    /** Returns {@code this mod other}, or empty if {@code other == 0}. */
    public Optional<U8> tryRem(U8 other) {
        return other.isZero() ? Optional.empty() : Optional.of(rem(other));
    }

    /** Tests whether this value is a multiple of {@code divisor}. Only zero is a multiple of zero. */
    public boolean isMultipleOf(U8 divisor) {
        return UMath.isMultipleOf(bits, divisor.bits);
    }

    /** Rounds up to the next multiple of {@code multiple}. */
    public U8 nextMultipleOf(U8 multiple) {
        return fromBits(UMath.nextMultipleOf(bits, multiple.bits));
    }

    /** Rounds up to the next multiple of {@code multiple}, or empty on zero/overflow. */
    public Optional<U8> tryNextMultipleOf(U8 multiple) {
        if (multiple.isZero()) {
            return Optional.empty();
        }
        U8 remainder = rem(multiple);
        return remainder.isZero() ? Optional.of(this) : tryAdd(multiple.wrappingSub(remainder));
    }

    /** Returns the integer square root, rounded down. */
    public U8 isqrt() {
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
    public U8 nextPowerOfTwo() {
        return fromBits(UMath.nextPowerOfTwo(bits));
    }

    /** Returns the smallest power of two {@code >= this}, or empty on overflow. */
    public Optional<U8> tryNextPowerOfTwo() {
        return toInt() > 128 ? Optional.empty() : Optional.of(nextPowerOfTwo());
    }

    /** Returns {@code true} if this value is {@code 0}. */
    public boolean isZero() {
        return bits == 0;
    }

    @Override
    public int compareTo(U8 other) {
        return UMath.compare(bits, other.bits);
    }

    /** Returns {@code true} if {@code this < other}. */
    public boolean lt(U8 other) {
        return UMath.lt(bits, other.bits);
    }

    /** Returns {@code true} if {@code this <= other}. */
    public boolean le(U8 other) {
        return UMath.le(bits, other.bits);
    }

    /** Returns {@code true} if {@code this > other}. */
    public boolean gt(U8 other) {
        return UMath.gt(bits, other.bits);
    }

    /** Returns {@code true} if {@code this >= other}. */
    public boolean ge(U8 other) {
        return UMath.ge(bits, other.bits);
    }

    /** Returns the smaller of {@code this} and {@code other}. */
    public U8 min(U8 other) {
        return le(other) ? this : other;
    }

    /** Returns the larger of {@code this} and {@code other}. */
    public U8 max(U8 other) {
        return ge(other) ? this : other;
    }

    /** Clamps this value into {@code [min, max]}. */
    public U8 clamp(U8 min, U8 max) {
        return fromBits(UMath.clamp(bits, min.bits, max.bits));
    }

    /** Returns {@code |this - other|}. */
    public U8 absDiff(U8 other) {
        return fromBits(UMath.absDiff(bits, other.bits));
    }

    /** Returns {@code this - other} as a signed {@code int}. The difference always fits. */
    public OptionalInt trySignedDiff(U8 other) {
        return OptionalInt.of(toInt() - other.toInt());
    }

    /** Returns {@code floor((this + other) / 2)} without overflow. */
    public U8 midpoint(U8 other) {
        return fromBits(UMath.midpoint(bits, other.bits));
    }

    /** Returns bitwise AND. */
    public U8 and(U8 other) {
        return fromBits((byte) (bits & other.bits));
    }

    /** Returns bitwise OR. */
    public U8 or(U8 other) {
        return fromBits((byte) (bits | other.bits));
    }

    /** Returns bitwise XOR. */
    public U8 xor(U8 other) {
        return fromBits((byte) (bits ^ other.bits));
    }

    /** Returns bitwise complement within 8 bits. */
    public U8 not() {
        return fromBits((byte) ~bits);
    }

    /** Shifts left by {@code distance & 7} bits. */
    public U8 shl(int distance) {
        return fromBits((byte) (bits << (distance & 7)));
    }

    /** Shifts right logically by {@code distance & 7} bits. */
    public U8 shr(int distance) {
        return fromBits((byte) (toInt() >>> (distance & 7)));
    }

    /** Shifts left by {@code distance}, returning empty if outside {@code [0, 7]}. */
    public Optional<U8> tryShl(int distance) {
        return (distance < 0 || distance >= BITS) ? Optional.empty() : Optional.of(shl(distance));
    }

    /** Shifts right logically by {@code distance}, returning empty if outside {@code [0, 7]}. */
    public Optional<U8> tryShr(int distance) {
        return (distance < 0 || distance >= BITS) ? Optional.empty() : Optional.of(shr(distance));
    }

    /** Returns the number of leading zero bits. */
    public int leadingZeros() {
        return UMath.leadingZeros(bits);
    }

    /** Returns the number of trailing zero bits ({@code 8} for 0). */
    public int trailingZeros() {
        return UMath.trailingZeros(bits);
    }

    /** Returns the population count. */
    public int countOnes() {
        return UMath.countOnes(bits);
    }

    /** Rotates left by {@code distance & 7} bits. */
    public U8 rotateLeft(int distance) {
        return fromBits(UMath.rotateLeft(bits, distance));
    }

    /** Rotates right by {@code distance & 7} bits. */
    public U8 rotateRight(int distance) {
        return fromBits(UMath.rotateRight(bits, distance));
    }

    /** Returns this value (byte reversal is identity for 8 bits). */
    public U8 reverseBytes() {
        return this;
    }

    /** Reverses the bit order within 8 bits. */
    public U8 reverseBits() {
        return fromBits(UMath.reverseBits(bits));
    }

    /** Formats as base-10 text. */
    @Override
    public String toString() {
        return UMath.toUnsignedString(bits);
    }

    /** Formats in {@code radix}. */
    public String toString(int radix) {
        return UMath.toUnsignedString(bits, radix);
    }

    /** Formats as 2 lowercase hexadecimal digits. */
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

    /** Writes 2 lowercase ASCII hexadecimal digits and returns the number of bytes written. */
    public int writeFixedHexAscii(byte[] dst, int off) {
        return UMath.writeFixedHexAscii(dst, off, bits);
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        return obj instanceof U8 && bits == ((U8) obj).bits;
    }

    @Override
    public int hashCode() {
        return toInt();
    }
}
