// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

/**
 * Short factories for unsigned values and raw bit patterns.
 *
 * <p>Each width has two factories. For example, {@link #u32(long)} checks the value
 * like {@link U32#of(long)}, and {@link #u32Bits(int)} preserves the bits like
 * {@link U32#fromBits(int)}. Use a static import alongside
 * {@link dev.gateguardian.umath.annotation.Unsigned}.
 */
public final class Unsigned {
    private Unsigned() {}

    /** Constructs a {@link U8} from an exact {@code long} in {@code [0, 255]}. */
    public static U8 u8(long value) {
        return U8.of(value);
    }

    /** Wraps raw 8-bit two's-complement bits as a {@link U8}. */
    public static U8 u8Bits(@dev.gateguardian.umath.annotation.Unsigned byte bits) {
        return U8.fromBits(bits);
    }

    /** Constructs a {@link U16} from an exact {@code long} in {@code [0, 65535]}. */
    public static U16 u16(long value) {
        return U16.of(value);
    }

    /** Wraps raw 16-bit two's-complement bits as a {@link U16}. */
    public static U16 u16Bits(@dev.gateguardian.umath.annotation.Unsigned short bits) {
        return U16.fromBits(bits);
    }

    /** Constructs a {@link U32} from an exact {@code long} in {@code [0, 0xFFFF_FFFFL]}. */
    public static U32 u32(long value) {
        return U32.of(value);
    }

    /** Wraps raw 32-bit two's-complement bits as a {@link U32}. */
    public static U32 u32Bits(@dev.gateguardian.umath.annotation.Unsigned int bits) {
        return U32.fromBits(bits);
    }

    /** Constructs a {@link U64} from a non-negative {@code long}. */
    public static U64 u64(long value) {
        return U64.of(value);
    }

    /** Wraps raw 64-bit two's-complement bits as a {@link U64}. */
    public static U64 u64Bits(@dev.gateguardian.umath.annotation.Unsigned long bits) {
        return U64.fromBits(bits);
    }

    /** Constructs a {@link U128} from a non-negative {@code long}. */
    public static U128 u128(long value) {
        return U128.of(value);
    }

    /** Wraps raw high and low 64-bit limbs as a {@link U128}. */
    public static U128 u128Bits(
            @dev.gateguardian.umath.annotation.Unsigned long hiBits,
            @dev.gateguardian.umath.annotation.Unsigned long loBits) {
        return U128.fromBits(hiBits, loBits);
    }
}
