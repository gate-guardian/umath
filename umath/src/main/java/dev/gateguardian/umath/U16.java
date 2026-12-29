// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import dev.gateguardian.umath.annotation.Unsigned;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalInt;
import org.jspecify.annotations.Nullable;

/**
 * An immutable unsigned 16-bit integer in {@code [0, 2^16 - 1]}.
 *
 * <p>This class is value-based. Compare instances with {@link #equals(Object)}.
 */
public final class U16 implements Comparable<U16> {
    public static final int BITS = Short.SIZE;
    public static final int BYTES = Short.BYTES;

    private static final U16[] CACHE = new U16[256];

    static {
        for (int i = 0; i < CACHE.length; i++) {
            CACHE[i] = new U16((short) i);
        }
    }

    public static final U16 ZERO = CACHE[0];
    public static final U16 ONE = CACHE[1];
    public static final U16 MAX = new U16((short) 0xFFFF);

    private final short bits;

    private U16(short bits) {
        this.bits = bits;
    }

    /** Wraps raw 16-bit two's-complement bits as a {@code U16}. */
    public static U16 fromBits(@Unsigned short bits) {
        if ((bits & ~0xFF) == 0) {
            return CACHE[bits];
        }
        return bits == -1 ? MAX : new U16(bits);
    }

    /** Wraps an unsigned UTF-16 code unit {@code char} as a {@code U16}. */
    public static U16 fromChar(char value) {
        return fromBits((short) value);
    }

    /**
     * Constructs a {@code U16} from an exact {@code long} in {@code [0, 65535]}.
     *
     * @throws IllegalArgumentException if {@code value} is out of range
     */
    public static U16 of(long value) {
        if (value < 0L || value > 0xFFFFL) {
            throw new IllegalArgumentException("Value out of range for U16: " + value);
        }
        return fromBits((short) value);
    }

    /** Returns a {@code U16} if {@code value} is in {@code [0, 65535]}, otherwise empty. */
    public static Optional<U16> tryOf(long value) {
        return (value < 0L || value > 0xFFFFL) ? Optional.empty() : Optional.of(fromBits((short) value));
    }

    /** Clamps {@code value} into {@code [0, 65535]} and returns the resulting {@code U16}. */
    public static U16 saturatingOf(long value) {
        if (value <= 0L) {
            return ZERO;
        }
        if (value >= 0xFFFFL) {
            return MAX;
        }
        return fromBits((short) value);
    }

    /** Reads a big-endian {@code U16} from {@code buf} at {@code off}. */
    public static U16 readBE(byte[] buf, int off) {
        return fromBits(UMath.readU16BE(buf, off));
    }

    /** Reads a little-endian {@code U16} from {@code buf} at {@code off}. */
    public static U16 readLE(byte[] buf, int off) {
        return fromBits(UMath.readU16LE(buf, off));
    }

    /** Reads a big-endian {@code U16} from {@code buf} at absolute offset {@code off}. */
    public static U16 readBE(ByteBuffer buf, int off) {
        return fromBits(UMath.readU16BE(buf, off));
    }

    /** Reads a little-endian {@code U16} from {@code buf} at absolute offset {@code off}. */
    public static U16 readLE(ByteBuffer buf, int off) {
        return fromBits(UMath.readU16LE(buf, off));
    }

    /** Parses a decimal {@code U16}. */
    public static U16 parse(CharSequence s) {
        return fromBits(UMath.parseU16(s));
    }

    /** Parses a {@code U16} in {@code radix}. */
    public static U16 parse(CharSequence s, int radix) {
        return fromBits(UMath.parseU16(s, radix));
    }

    /** Parses a {@code U16} from {@code s[begin..end)} in {@code radix}. */
    public static U16 parse(CharSequence s, int begin, int end, int radix) {
        return fromBits(UMath.parseU16(s, begin, end, radix));
    }

    /** Attempts to parse a decimal {@code U16}, returning empty on invalid input. */
    public static Optional<U16> tryParse(CharSequence s) {
        return tryParse(s, 10);
    }

    /** Attempts to parse a {@code U16} in {@code radix}, returning empty on invalid input. */
    public static Optional<U16> tryParse(CharSequence s, int radix) {
        try {
            return Optional.of(parse(s, radix));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Writes this {@code U16} in big-endian byte order to {@code dst[off..off+2)}. */
    public void writeBE(byte[] dst, int off) {
        UMath.writeU16BE(dst, off, bits);
    }

    /** Writes this {@code U16} in little-endian byte order to {@code dst[off..off+2)}. */
    public void writeLE(byte[] dst, int off) {
        UMath.writeU16LE(dst, off, bits);
    }

    /** Writes this {@code U16} in big-endian byte order at absolute offset {@code off}. */
    public void writeBE(ByteBuffer dst, int off) {
        UMath.writeU16BE(dst, off, bits);
    }

    /** Writes this {@code U16} in little-endian byte order at absolute offset {@code off}. */
    public void writeLE(ByteBuffer dst, int off) {
        UMath.writeU16LE(dst, off, bits);
    }

    /** Returns the raw 16-bit two's-complement representation. */
    public @Unsigned short bits() {
        return bits;
    }

    /** Returns this unsigned 16-bit value as a Java {@code char}. */
    public char toChar() {
        return (char) bits;
    }

    /** Zero-extends to a non-negative {@code int} in {@code [0, 65535]}. */
    public int toInt() {
        return UMath.toUnsignedInt(bits);
    }

    /** Zero-extends to a non-negative {@code long} in {@code [0, 65535]}. */
    public long toLong() {
        return UMath.toUnsignedLong(bits);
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

    /** Explicitly truncates to the low 8 bits as {@link U8}. */
    public U8 truncateToU8() {
        return U8.fromBits((byte) bits);
    }

    /** Safely narrows to {@link U8} if {@code <= 255}, otherwise empty. */
    public Optional<U8> tryToU8() {
        int v = toInt();
        return v > 0xFF ? Optional.empty() : Optional.of(U8.fromBits((byte) v));
    }

    /** Converts to signed {@code byte} if in {@code [0, 127]}, otherwise empty. */
    public Optional<Byte> tryToByte() {
        int v = toInt();
        return v > Byte.MAX_VALUE ? Optional.empty() : Optional.of((byte) v);
    }

    /** Converts to signed {@code short} if in {@code [0, 32767]}, otherwise empty. */
    public Optional<Short> tryToShort() {
        return bits >= 0 ? Optional.of(bits) : Optional.empty();
    }

    /** Returns {@code (this + other) mod 2^16}. */
    public U16 wrappingAdd(U16 other) {
        return fromBits(UMath.wrappingAdd(bits, other.bits));
    }

    /** Returns {@code (this - other) mod 2^16}. */
    public U16 wrappingSub(U16 other) {
        return fromBits(UMath.wrappingSub(bits, other.bits));
    }

    /** Returns {@code (this * other) mod 2^16}. */
    public U16 wrappingMul(U16 other) {
        return fromBits(UMath.wrappingMul(bits, other.bits));
    }

    /** Returns {@code min(this + other, 65535)}. */
    public U16 saturatingAdd(U16 other) {
        return fromBits(UMath.saturatingAdd(bits, other.bits));
    }

    /** Adds a signed offset, clamping the result to {@code [ZERO, MAX]}. */
    public U16 saturatingAddSigned(int delta) {
        return fromBits(UMath.saturatingAddSigned(bits, delta));
    }

    /** Returns {@code max(this - other, 0)}. */
    public U16 saturatingSub(U16 other) {
        return fromBits(UMath.saturatingSub(bits, other.bits));
    }

    /** Returns {@code min(this * other, 65535)}. */
    public U16 saturatingMul(U16 other) {
        return fromBits(UMath.saturatingMul(bits, other.bits));
    }

    /** Returns {@code this + other}, throwing {@link ArithmeticException} on overflow. */
    public U16 strictAdd(U16 other) {
        return fromBits(UMath.strictAdd(bits, other.bits));
    }

    /** Returns {@code this - other}, throwing {@link ArithmeticException} on underflow. */
    public U16 strictSub(U16 other) {
        return fromBits(UMath.strictSub(bits, other.bits));
    }

    /** Returns {@code this * other}, throwing {@link ArithmeticException} on overflow. */
    public U16 strictMul(U16 other) {
        return fromBits(UMath.strictMul(bits, other.bits));
    }

    /** Returns {@code this + other}, or empty on overflow. */
    public Optional<U16> tryAdd(U16 other) {
        return UMath.willAddOverflow(bits, other.bits) ? Optional.empty() : Optional.of(wrappingAdd(other));
    }

    /** Adds a signed offset, or returns empty if the result is outside {@code [ZERO, MAX]}. */
    public Optional<U16> tryAddSigned(int delta) {
        return tryOf(toLong() + delta);
    }

    /** Returns {@code this - other}, or empty on underflow. */
    public Optional<U16> trySub(U16 other) {
        return UMath.willSubUnderflow(bits, other.bits) ? Optional.empty() : Optional.of(wrappingSub(other));
    }

    /** Returns {@code this * other}, or empty on overflow. */
    public Optional<U16> tryMul(U16 other) {
        return UMath.willMulOverflow(bits, other.bits) ? Optional.empty() : Optional.of(wrappingMul(other));
    }

    /** Returns the full 32-bit unsigned product as {@link U32}. */
    public U32 wideningMul(U16 other) {
        return U32.fromBits(UMath.wideningMul(bits, other.bits));
    }

    /** Returns {@code floor(this / other)}. */
    public U16 div(U16 other) {
        return fromBits(UMath.div(bits, other.bits));
    }

    /** Returns {@code this mod other}. */
    public U16 rem(U16 other) {
        return fromBits(UMath.rem(bits, other.bits));
    }

    /** Returns {@code ceil(this / other)}. */
    public U16 divCeil(U16 other) {
        return fromBits(UMath.divCeil(bits, other.bits));
    }

    /** Returns {@code floor(this / other)}, or empty if {@code other == 0}. */
    public Optional<U16> tryDiv(U16 other) {
        return other.isZero() ? Optional.empty() : Optional.of(div(other));
    }

    /** Returns {@code this mod other}, or empty if {@code other == 0}. */
    public Optional<U16> tryRem(U16 other) {
        return other.isZero() ? Optional.empty() : Optional.of(rem(other));
    }

    /** Tests whether this value is a multiple of {@code divisor}. Only zero is a multiple of zero. */
    public boolean isMultipleOf(U16 divisor) {
        return UMath.isMultipleOf(bits, divisor.bits);
    }

    /** Rounds up to the next multiple of {@code multiple}. */
    public U16 nextMultipleOf(U16 multiple) {
        return fromBits(UMath.nextMultipleOf(bits, multiple.bits));
    }

    /** Rounds up to the next multiple of {@code multiple}, or empty on zero/overflow. */
    public Optional<U16> tryNextMultipleOf(U16 multiple) {
        if (multiple.isZero()) {
            return Optional.empty();
        }
        U16 remainder = rem(multiple);
        return remainder.isZero() ? Optional.of(this) : tryAdd(multiple.wrappingSub(remainder));
    }

    /** Returns the integer square root, rounded down. */
    public U16 isqrt() {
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
    public U16 nextPowerOfTwo() {
        return fromBits(UMath.nextPowerOfTwo(bits));
    }

    /** Returns the smallest power of two {@code >= this}, or empty on overflow. */
    public Optional<U16> tryNextPowerOfTwo() {
        return toInt() > 32768 ? Optional.empty() : Optional.of(nextPowerOfTwo());
    }

    /** Returns {@code true} if this value is {@code 0}. */
    public boolean isZero() {
        return bits == 0;
    }

    @Override
    public int compareTo(U16 other) {
        return UMath.compare(bits, other.bits);
    }

    /** Returns {@code true} if {@code this < other}. */
    public boolean lt(U16 other) {
        return UMath.lt(bits, other.bits);
    }

    /** Returns {@code true} if {@code this <= other}. */
    public boolean le(U16 other) {
        return UMath.le(bits, other.bits);
    }

    /** Returns {@code true} if {@code this > other}. */
    public boolean gt(U16 other) {
        return UMath.gt(bits, other.bits);
    }

    /** Returns {@code true} if {@code this >= other}. */
    public boolean ge(U16 other) {
        return UMath.ge(bits, other.bits);
    }

    /** Returns the smaller of {@code this} and {@code other}. */
    public U16 min(U16 other) {
        return le(other) ? this : other;
    }

    /** Returns the larger of {@code this} and {@code other}. */
    public U16 max(U16 other) {
        return ge(other) ? this : other;
    }

    /** Clamps this value into {@code [min, max]}. */
    public U16 clamp(U16 min, U16 max) {
        return fromBits(UMath.clamp(bits, min.bits, max.bits));
    }

    /** Returns {@code |this - other|}. */
    public U16 absDiff(U16 other) {
        return fromBits(UMath.absDiff(bits, other.bits));
    }

    /** Returns {@code this - other} as a signed {@code int}. The difference always fits. */
    public OptionalInt trySignedDiff(U16 other) {
        return OptionalInt.of(toInt() - other.toInt());
    }

    /** Returns {@code floor((this + other) / 2)} without overflow. */
    public U16 midpoint(U16 other) {
        return fromBits(UMath.midpoint(bits, other.bits));
    }

    /** Returns bitwise AND. */
    public U16 and(U16 other) {
        return fromBits((short) (bits & other.bits));
    }

    /** Returns bitwise OR. */
    public U16 or(U16 other) {
        return fromBits((short) (bits | other.bits));
    }

    /** Returns bitwise XOR. */
    public U16 xor(U16 other) {
        return fromBits((short) (bits ^ other.bits));
    }

    /** Returns bitwise complement within 16 bits. */
    public U16 not() {
        return fromBits((short) ~bits);
    }

    /** Shifts left by {@code distance & 15} bits. */
    public U16 shl(int distance) {
        return fromBits((short) (bits << (distance & 15)));
    }

    /** Shifts right logically by {@code distance & 15} bits. */
    public U16 shr(int distance) {
        return fromBits((short) (toInt() >>> (distance & 15)));
    }

    /** Shifts left by {@code distance}, returning empty if outside {@code [0, 15]}. */
    public Optional<U16> tryShl(int distance) {
        return (distance < 0 || distance >= BITS) ? Optional.empty() : Optional.of(shl(distance));
    }

    /** Shifts right logically by {@code distance}, returning empty if outside {@code [0, 15]}. */
    public Optional<U16> tryShr(int distance) {
        return (distance < 0 || distance >= BITS) ? Optional.empty() : Optional.of(shr(distance));
    }

    /** Returns the number of leading zero bits. */
    public int leadingZeros() {
        return UMath.leadingZeros(bits);
    }

    /** Returns the number of trailing zero bits ({@code 16} for 0). */
    public int trailingZeros() {
        return UMath.trailingZeros(bits);
    }

    /** Returns the population count. */
    public int countOnes() {
        return UMath.countOnes(bits);
    }

    /** Rotates left by {@code distance & 15} bits. */
    public U16 rotateLeft(int distance) {
        return fromBits(UMath.rotateLeft(bits, distance));
    }

    /** Rotates right by {@code distance & 15} bits. */
    public U16 rotateRight(int distance) {
        return fromBits(UMath.rotateRight(bits, distance));
    }

    /** Reverses byte order. */
    public U16 reverseBytes() {
        return fromBits(UMath.reverseBytes(bits));
    }

    /** Reverses bit order within 16 bits. */
    public U16 reverseBits() {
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

    /** Formats as 4 lowercase hexadecimal digits. */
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

    /** Writes 4 lowercase ASCII hexadecimal digits and returns the number of bytes written. */
    public int writeFixedHexAscii(byte[] dst, int off) {
        return UMath.writeFixedHexAscii(dst, off, bits);
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        return obj instanceof U16 && bits == ((U16) obj).bits;
    }

    @Override
    public int hashCode() {
        return toInt();
    }
}
