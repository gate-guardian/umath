// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import static dev.gateguardian.umath.Unsigned.u128;
import static dev.gateguardian.umath.Unsigned.u128Bits;
import static dev.gateguardian.umath.Unsigned.u16;
import static dev.gateguardian.umath.Unsigned.u16Bits;
import static dev.gateguardian.umath.Unsigned.u32;
import static dev.gateguardian.umath.Unsigned.u32Bits;
import static dev.gateguardian.umath.Unsigned.u64;
import static dev.gateguardian.umath.Unsigned.u64Bits;
import static dev.gateguardian.umath.Unsigned.u8;
import static dev.gateguardian.umath.Unsigned.u8Bits;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ValueTypesTest {
    @Test
    void factoriesPreserveUnsignedValuesAndRawBits() {
        for (int i = 0; i < 256; i++) {
            assertEquals(i, u8Bits((byte) i).toInt());
            assertEquals(u8(i), u8Bits((byte) i));
        }
        assertEquals(U8.MAX, u8(255L));
        assertEquals(U16.MAX, u16(65535L));
        assertEquals(U32.MAX, u32(0xFFFF_FFFFL));
        assertEquals(U64.MAX, u64Bits(-1L));
        assertEquals(U128.MAX, u128Bits(-1L, -1L));

        assertEquals(U16.fromChar('\uFFFF'), U16.MAX);
        assertEquals('\u1234', u16Bits((short) 0x1234).toChar());
        assertEquals(u32Bits(-1), u32(4294967295L));
        assertEquals(U128.fromLimbs(u64(1), u64(2)), u128Bits(1L, 2L));
        assertEquals(U128.MAX, U128.parse("340282366920938463463374607431768211455"));
    }

    @Test
    void shortFactoriesCheckTheFullLongBeforeNarrowing() {
        assertThrows(IllegalArgumentException.class, () -> u8(0x1_0000_0001L));
        assertThrows(IllegalArgumentException.class, () -> u16(0x1_0000_0001L));
        assertThrows(IllegalArgumentException.class, () -> u32(-1));
        assertThrows(IllegalArgumentException.class, () -> u64(-1L));
        assertThrows(IllegalArgumentException.class, () -> u128(-1L));
    }

    @Test
    void conversionsRoundTripAndNarrowSafely() {
        assertEquals(255, U8.MAX.toShort());
        assertEquals(65535, U16.MAX.toInt());
        assertEquals(0xFFFF_FFFFL, U32.MAX.toLong());
        assertEquals(U8.MAX, u8(255).toU16().toU32().toU64().toU128().tryToU8().get());
        assertEquals(U16.MAX, u16(65535).toU32().toU64().toU128().tryToU16().get());
        assertEquals(U32.MAX, u32(0xFFFF_FFFFL).toU64().toU128().tryToU32().get());
        assertEquals(U64.MAX, u64Bits(-1L).toU128().tryToU64().get());

        assertFalse(u16(256).tryToU8().isPresent());
        assertFalse(u32(65536).tryToU16().isPresent());
        assertFalse(u64Bits(0x1_0000_0000L).tryToU32().isPresent());
        assertFalse(u128Bits(1L, 0L).tryToU64().isPresent());

        assertFalse(u8(128).tryToByte().isPresent());
        assertEquals((byte) 127, u8(127).tryToByte().get().byteValue());
        assertEquals(Short.MAX_VALUE, u16(Short.MAX_VALUE).tryToShort().get().shortValue());
        assertFalse(u16(32768).tryToShort().isPresent());
        assertEquals(Integer.MAX_VALUE, u32(Integer.MAX_VALUE).tryToInt().getAsInt());
        assertFalse(u32(0x8000_0000L).tryToInt().isPresent());
        assertFalse(u64Bits(Long.MIN_VALUE).tryToLong().isPresent());
        assertEquals(Long.MAX_VALUE, u64(Long.MAX_VALUE).tryToLong().getAsLong());
        assertFalse(u128Bits(1L, 0L).tryToLong().isPresent());

        assertEquals(u8(0xCD), u16(0xABCD).truncateToU8());
        assertEquals(u16(0xBEEF), u32(0xDEADBEEFL).truncateToU16());
        assertEquals(u32(0x76543210L), u64Bits(0xFEDCBA9876543210L).truncateToU32());
        assertEquals(
                u64Bits(0x1122334455667788L),
                u128Bits(0x99L, 0x1122334455667788L).truncateToU64());
    }

    @Test
    void factoriesAndParsersHandleInvalidInputs() {
        assertEquals(U8.MAX, U8.saturatingOf(999));
        assertEquals(U8.ZERO, U8.saturatingOf(-5));
        assertEquals(U16.MAX, U16.saturatingOf(999999));
        assertEquals(U32.MAX, U32.saturatingOf(Long.MAX_VALUE));
        assertEquals(U64.ZERO, U64.saturatingOf(-1L));
        assertEquals(U128.ZERO, U128.saturatingOf(-1L));

        assertThrows(IllegalArgumentException.class, () -> U8.of(256));
        assertThrows(IllegalArgumentException.class, () -> U16.of(-1));
        assertThrows(IllegalArgumentException.class, () -> U32.of(0x1_0000_0000L));
        assertThrows(IllegalArgumentException.class, () -> U64.of(-1L));
        assertThrows(IllegalArgumentException.class, () -> U128.of(-1L));

        assertFalse(U8.tryParse("bad").isPresent());
        assertFalse(U16.tryParse("bad").isPresent());
        assertFalse(U32.tryParse("bad").isPresent());
        assertFalse(U64.tryParse("bad").isPresent());
        assertEquals(U64.MAX, U64.tryParse("18446744073709551615").get());
        assertFalse(U64.tryParse("18446744073709551616").isPresent());
        assertFalse(U128.tryParse("bad").isPresent());
    }

    @Test
    void tryArithmeticDistinguishesValidResultsFromFailure() {
        assertEquals(U8.MAX, u8(254).tryAdd(U8.ONE).get());
        assertFalse(U8.MAX.tryAdd(U8.ONE).isPresent());
        assertEquals(U16.ZERO, U16.ONE.trySub(U16.ONE).get());
        assertFalse(U16.ZERO.trySub(U16.ONE).isPresent());
        assertEquals(U32.MAX, U32.MAX.tryMul(U32.ONE).get());
        assertFalse(U32.MAX.tryMul(u32(2)).isPresent());

        assertEquals(u64(Long.MAX_VALUE), U64.MAX.tryDiv(u64(2)).get());
        assertEquals(U64.ONE, U64.MAX.tryRem(u64(2)).get());
        assertFalse(U64.ONE.tryDiv(U64.ZERO).isPresent());
        assertFalse(U64.ONE.tryRem(U64.ZERO).isPresent());
    }

    @Test
    void signedOffsetsKeepTheirSignAndFullRange() {
        assertEquals(u8(255), U8.ZERO.tryAddSigned(255).get());
        assertEquals(-255, U8.ZERO.trySignedDiff(U8.MAX).getAsInt());
        assertEquals(U8.MAX, U8.ONE.saturatingAddSigned(Integer.MAX_VALUE));
        assertFalse(U8.ONE.tryAddSigned(Integer.MAX_VALUE).isPresent());
        assertEquals(U16.ZERO, U16.MAX.tryAddSigned(-65535).get());
        assertEquals(65535, U16.MAX.trySignedDiff(U16.ZERO).getAsInt());
        assertEquals(U16.ZERO, U16.MAX.saturatingAddSigned(Integer.MIN_VALUE));
        assertFalse(U16.MAX.tryAddSigned(Integer.MIN_VALUE).isPresent());

        U32 half32 = u32Bits(Integer.MIN_VALUE);
        assertEquals(U32.ZERO, half32.tryAddSigned(Integer.MIN_VALUE).get());
        assertEquals(Integer.MIN_VALUE, U32.ZERO.trySignedDiff(half32).getAsInt());
        assertFalse(half32.trySignedDiff(U32.ZERO).isPresent());

        assertEquals(u64(76), u64(100).tryAddSigned(-24).get());
        assertEquals(U64.ZERO, u64(10).saturatingAddSigned(-20));
        assertEquals(-20L, u64(10).trySignedDiff(u64(30)).getAsLong());
        U64 half64 = u64Bits(Long.MIN_VALUE);
        assertEquals(U64.ZERO, half64.tryAddSigned(Long.MIN_VALUE).get());
        assertEquals(Long.MIN_VALUE, U64.ZERO.trySignedDiff(half64).getAsLong());
        assertFalse(half64.trySignedDiff(U64.ZERO).isPresent());
    }

    @Test
    void signedOffsetsCrossTheU128LimbBoundary() {
        U128 boundary = u128Bits(1L, 0L);
        U128 below = U64.MAX.toU128();
        assertEquals(boundary, below.saturatingAddSigned(1));
        assertEquals(below, boundary.tryAddSigned(-1).get());
        assertEquals(1L, boundary.trySignedDiff(below).getAsLong());
        assertEquals(-1L, below.trySignedDiff(boundary).getAsLong());

        U128 lower = u128Bits(0L, Long.MIN_VALUE);
        assertEquals(lower, boundary.tryAddSigned(Long.MIN_VALUE).get());
        assertEquals(Long.MIN_VALUE, lower.trySignedDiff(boundary).getAsLong());
        assertFalse(boundary.trySignedDiff(lower).isPresent());
        assertFalse(U128.MAX.trySignedDiff(U128.ZERO).isPresent());
        assertFalse(U128.ZERO.trySignedDiff(U128.MAX).isPresent());
        assertFalse(U128.MAX.tryAddSigned(1).isPresent());
        assertEquals(U128.MAX, U128.MAX.saturatingAddSigned(1));
        assertEquals(U128.ZERO, U128.ONE.saturatingAddSigned(Long.MIN_VALUE));
    }

    @Test
    void integerRootsAndLogsRoundDown() {
        assertEquals(u8(15), U8.MAX.isqrt());
        assertEquals(u16(255), U16.MAX.isqrt());
        assertEquals(u32(4), u32(17).isqrt());
        assertEquals(U32.MAX.toU64(), U64.MAX.isqrt());
        assertEquals(U64.MAX.toU128(), U128.MAX.isqrt());
        assertEquals(U128.ZERO, U128.ZERO.isqrt());
        assertEquals(7, U8.MAX.ilog2());
        assertEquals(4, U16.MAX.ilog10());
        assertEquals(10, u32(1024).ilog2());
        assertEquals(2, u32(999).ilog10());
        assertEquals(63, U64.MAX.ilog2());
        assertEquals(38, U128.MAX.ilog10());

        assertThrows(ArithmeticException.class, U8.ZERO::ilog2);
        assertThrows(ArithmeticException.class, U8.ZERO::ilog10);
        assertThrows(ArithmeticException.class, U16.ZERO::ilog2);
        assertThrows(ArithmeticException.class, U16.ZERO::ilog10);
        assertThrows(ArithmeticException.class, U32.ZERO::ilog2);
        assertThrows(ArithmeticException.class, U32.ZERO::ilog10);
        assertThrows(ArithmeticException.class, U64.ZERO::ilog2);
        assertThrows(ArithmeticException.class, U64.ZERO::ilog10);
        assertThrows(ArithmeticException.class, U128.ZERO::ilog2);
        assertThrows(ArithmeticException.class, U128.ZERO::ilog10);
    }

    @Test
    void onlyZeroIsAMultipleOfZero() {
        assertTrue(U8.ZERO.isMultipleOf(U8.ZERO));
        assertFalse(U8.ONE.isMultipleOf(U8.ZERO));
        assertTrue(U16.ZERO.isMultipleOf(U16.ZERO));
        assertFalse(U16.ONE.isMultipleOf(U16.ZERO));
        assertTrue(U32.ZERO.isMultipleOf(U32.ZERO));
        assertFalse(U32.ONE.isMultipleOf(U32.ZERO));
        assertTrue(U64.ZERO.isMultipleOf(U64.ZERO));
        assertFalse(U64.MAX.isMultipleOf(U64.ZERO));
        assertTrue(U128.ZERO.isMultipleOf(U128.ZERO));
        assertFalse(U128.MAX.isMultipleOf(U128.ZERO));
        assertTrue(u32(12).isMultipleOf(u32(4)));
        assertFalse(u32(13).isMultipleOf(u32(4)));
        assertTrue(u128Bits(3L, 0L).isMultipleOf(u128Bits(1L, 0L)));
    }

    @Test
    void tryBitOperationsRespectTheValueWidth() {
        assertEquals(u8(128), U8.MAX.tryShl(7).get());
        assertEquals(U8.ONE, U8.MAX.tryShr(7).get());
        assertFalse(U8.ONE.tryShl(-1).isPresent());
        assertFalse(U8.ONE.tryShr(U8.BITS).isPresent());
        assertEquals(u16(32768), u16(32767).tryNextPowerOfTwo().get());
        assertFalse(U16.MAX.tryNextPowerOfTwo().isPresent());
    }

    @Test
    void primitiveAndTypedWireFormatsAgree() {
        int length = 0xDEAD_BEEF;
        long flags = 0xFEDC_BA98_7654_3210L;
        byte[] bytes = new byte[U32.BYTES + U64.BYTES];
        UMath.writeU32BE(bytes, 0, length);
        UMath.writeU64BE(bytes, U32.BYTES, flags);
        assertEquals(u32Bits(length), U32.readBE(bytes, 0));
        assertEquals(u64Bits(flags), U64.readBE(bytes, U32.BYTES));

        u32Bits(length).writeLE(bytes, 0);
        u64Bits(flags).writeLE(bytes, U32.BYTES);
        assertEquals(length, UMath.readU32LE(bytes, 0));
        assertEquals(flags, UMath.readU64LE(bytes, U32.BYTES));
        assertEquals(UMath.toUnsignedString(length), u32Bits(length).toString());
        assertEquals(UMath.toUnsignedString(flags), u64Bits(flags).toString());
    }

    @Test
    void typedReadsAndWritesUseExplicitByteOrderAndAbsoluteOffsets() {
        byte[] bytes = {0, (byte) 0xAB, (byte) 0xCD, 0};
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        buffer.position(2);
        assertEquals(u16(0xABCD), U16.readBE(buffer, 1));
        assertEquals(u16(0xCDAB), U16.readLE(bytes, 1));

        u16(0x1234).writeLE(buffer, 1);
        assertEquals(u16(0x3412), U16.readBE(bytes, 1));
        u16(0x5678).writeBE(bytes, 1);
        assertEquals(u16(0x7856), U16.readLE(buffer, 1));
        assertEquals(2, buffer.position());
        assertEquals(ByteOrder.LITTLE_ENDIAN, buffer.order());
    }

    @Test
    void u128UuidAndByteOrderRoundTrip() {
        UUID uuid = UUID.fromString("f47ac10b-58cc-4372-a567-0e02b2c3d479");
        U128 val = U128.fromUuid(uuid);
        assertEquals(uuid, val.toUuid());
        assertEquals("f47ac10b58cc4372a5670e02b2c3d479", val.toFixedHex());

        byte[] bytes = new byte[16];
        val.writeBE(bytes, 0);
        assertEquals(val, U128.readBE(bytes, 0));
        val.writeLE(bytes, 0);
        assertEquals(val, U128.readLE(bytes, 0));

        ByteBuffer bb = ByteBuffer.allocate(24);
        val.writeBE(bb, 4);
        assertEquals(val, U128.readBE(bb, 4));
        val.writeLE(bb, 4);
        assertEquals(val, U128.readLE(bb, 4));

        assertEquals(val, val.reverseBytes().reverseBytes());
        assertEquals(val, val.reverseBits().reverseBits());
        assertTrue(U128.ONE.shl(127).isPowerOfTwo());
        assertEquals(u128Bits(Long.MIN_VALUE, 0L), u128Bits(Long.MIN_VALUE, 0L).nextPowerOfTwo());
        assertFalse(u128Bits(Long.MIN_VALUE, 1L).tryNextPowerOfTwo().isPresent());
        assertEquals(u64Bits(1L).toU128(), U128.ZERO.nextPowerOfTwo());
    }

    @Test
    void fixedWidthAsciiAndDecimalLengthAcrossWidths() {
        byte[] dst = new byte[34];
        for (int i = 0; i <= 255; i++) {
            U8 value = u8(i);
            String decimal = Integer.toString(i);
            assertEquals(decimal.length(), value.decimalLength());
            assertEquals(decimal.length(), value.writeAscii(dst, 1));
            assertEquals(decimal, new String(dst, 1, decimal.length(), StandardCharsets.US_ASCII));
            assertEquals(String.format(Locale.ROOT, "%02x", i), value.toFixedHex());
        }
        assertEquals(5, U16.MAX.decimalLength());
        assertEquals(10, U32.MAX.decimalLength());
        assertEquals(20, U64.MAX.decimalLength());
        assertEquals(2, U8.of(15).writeFixedHexAscii(dst, 0));
        assertEquals(4, U16.MAX.writeFixedHexAscii(dst, 2));
        assertEquals(8, U32.ONE.writeFixedHexAscii(dst, 6));
        assertEquals(16, U64.MAX.writeFixedHexAscii(dst, 14));
        assertEquals("0fffff00000001ffffffffffffffff", new String(dst, 0, 30, StandardCharsets.US_ASCII));

        U128 value = u128Bits(0x0123_4567_89ab_cdefL, 0xfedc_ba98_7654_3210L);
        assertEquals(32, value.writeFixedHexAscii(dst, 1));
        assertEquals("0123456789abcdeffedcba9876543210", new String(dst, 1, 32, StandardCharsets.US_ASCII));
        byte[] original = dst.clone();
        assertThrows(IndexOutOfBoundsException.class, () -> value.writeFixedHexAscii(dst, 3));
        assertArrayEquals(original, dst);
    }

    @Test
    void u128RejectsShortDestinationsBeforeWritingEitherLimb() {
        byte[] data = new byte[20];
        byte[] original = data.clone();
        assertThrows(IndexOutOfBoundsException.class, () -> U128.MAX.writeBE(data, 5));
        assertArrayEquals(original, data);
        assertThrows(IndexOutOfBoundsException.class, () -> U128.MAX.writeLE(data, 5));
        assertArrayEquals(original, data);

        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.position(1);
        buffer.limit(17);
        assertThrows(IndexOutOfBoundsException.class, () -> U128.MAX.writeBE(buffer, 2));
        assertArrayEquals(original, data);
        assertThrows(IndexOutOfBoundsException.class, () -> U128.MAX.writeLE(buffer, 2));
        assertArrayEquals(original, data);
        assertEquals(1, buffer.position());
        assertEquals(17, buffer.limit());
    }

    @Test
    void tryNextMultipleOfHandlesExactOverflowAndZero() {
        assertEquals(u8(252), u8(251).tryNextMultipleOf(u8(6)).get());
        assertEquals(U16.MAX, U16.MAX.tryNextMultipleOf(u16(3)).get());
        assertEquals(
                u32(0x8000_0000L),
                u32(1).tryNextMultipleOf(u32Bits(Integer.MIN_VALUE)).get());
        assertEquals(
                u64Bits(Long.MIN_VALUE),
                u64(Long.MAX_VALUE).tryNextMultipleOf(u64(2)).get());
        assertEquals(
                u128Bits(1L, 0L), u128Bits(0L, -1L).tryNextMultipleOf(u128(2L)).get());

        assertFalse(U8.MAX.tryNextMultipleOf(u8(2)).isPresent());
        assertFalse(U16.MAX.tryNextMultipleOf(u16(2)).isPresent());
        assertFalse(U32.MAX.tryNextMultipleOf(u32(2)).isPresent());
        assertFalse(U64.MAX.tryNextMultipleOf(u64(2)).isPresent());
        assertFalse(U128.MAX.tryNextMultipleOf(u128(2)).isPresent());
        assertFalse(U128.ONE.tryNextMultipleOf(U128.ZERO).isPresent());
        assertThrows(ArithmeticException.class, () -> U128.ONE.nextMultipleOf(U128.ZERO));
    }

    @Test
    void wideningMulPreservesFullProduct() {
        assertEquals(U16.of(255 * 255), U8.MAX.wideningMul(U8.MAX));
        assertEquals(U32.of(65535L * 65535L), U16.MAX.wideningMul(U16.MAX));
        assertEquals(U64.fromBits(0xFFFF_FFFE_0000_0001L), U32.MAX.wideningMul(U32.MAX));
        assertEquals(U128.fromBits(-2L, 1L), U64.MAX.wideningMul(U64.MAX));
    }
}
