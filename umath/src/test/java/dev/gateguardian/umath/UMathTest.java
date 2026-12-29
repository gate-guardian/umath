// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class UMathTest {
    @Test
    void strictOperationsThrowOnOverflowAndUnderflow() {
        assertThrows(ArithmeticException.class, () -> UMath.strictAdd((byte) 200, (byte) 100));
        assertThrows(ArithmeticException.class, () -> UMath.strictSub((byte) 1, (byte) 2));
        assertThrows(ArithmeticException.class, () -> UMath.strictMul((byte) 16, (byte) 16));

        assertThrows(ArithmeticException.class, () -> UMath.strictAdd((short) 0xFFFF, (short) 1));
        assertThrows(ArithmeticException.class, () -> UMath.strictSub((short) 0, (short) 1));
        assertThrows(ArithmeticException.class, () -> UMath.strictMul((short) 256, (short) 256));

        assertThrows(ArithmeticException.class, () -> UMath.strictAdd(-1, 1));
        assertThrows(ArithmeticException.class, () -> UMath.strictSub(0, 1));
        assertThrows(ArithmeticException.class, () -> UMath.strictMul(0x1_0000, 0x1_0000));

        assertThrows(ArithmeticException.class, () -> UMath.strictAdd(-1L, 1L));
        assertThrows(ArithmeticException.class, () -> UMath.strictSub(0L, 1L));
        assertThrows(ArithmeticException.class, () -> UMath.strictMul(Long.MIN_VALUE, 2L));
    }

    @Test
    void alignmentAndPowersOfTwo() {
        assertEquals((byte) 16, UMath.nextMultipleOf((byte) 13, (byte) 8));
        assertEquals((byte) 16, UMath.nextMultipleOf((byte) 16, (byte) 8));
        assertThrows(ArithmeticException.class, () -> UMath.nextMultipleOf((byte) 255, (byte) 8));
        assertThrows(ArithmeticException.class, () -> UMath.nextMultipleOf((byte) 1, (byte) 0));

        assertEquals((short) 512, UMath.nextMultipleOf((short) 500, (short) 64));
        assertThrows(ArithmeticException.class, () -> UMath.nextMultipleOf((short) 0xFFFF, (short) 16));

        assertEquals(-16, UMath.nextMultipleOf(-20, 16));
        assertThrows(ArithmeticException.class, () -> UMath.nextMultipleOf(-1, 16));

        assertEquals(-16L, UMath.nextMultipleOf(-20L, 16L));
        assertThrows(ArithmeticException.class, () -> UMath.nextMultipleOf(-1L, 16L));

        assertFalse(UMath.isPowerOfTwo((byte) 0));
        assertTrue(UMath.isPowerOfTwo((byte) 128));
        assertEquals((byte) 1, UMath.nextPowerOfTwo((byte) 0));
        assertEquals((byte) 128, UMath.nextPowerOfTwo((byte) 127));
        assertEquals((byte) 128, UMath.nextPowerOfTwo((byte) 128));
        assertThrows(ArithmeticException.class, () -> UMath.nextPowerOfTwo((byte) 129));

        assertEquals(Integer.MIN_VALUE, UMath.nextPowerOfTwo(Integer.MIN_VALUE));
        assertThrows(ArithmeticException.class, () -> UMath.nextPowerOfTwo(Integer.MIN_VALUE + 1));
        assertEquals(Long.MIN_VALUE, UMath.nextPowerOfTwo(Long.MIN_VALUE));
        assertThrows(ArithmeticException.class, () -> UMath.nextPowerOfTwo(Long.MIN_VALUE + 1L));
    }

    @Test
    void bitOperations() {
        assertEquals(0, UMath.leadingZeros((byte) 0x80));
        assertEquals(8, UMath.leadingZeros((byte) 0));
        assertEquals(8, UMath.trailingZeros((byte) 0));
        assertEquals(3, UMath.trailingZeros((byte) 0x08));
        assertEquals(8, UMath.countOnes((byte) -1));
        assertEquals((byte) 0x03, UMath.rotateLeft((byte) 0x81, 1));
        assertEquals((byte) 0x81, UMath.rotateRight((byte) 0x03, 1));
        assertEquals((byte) 0x4E, UMath.reverseBits((byte) 0x72));

        assertEquals(0, UMath.leadingZeros((short) 0x8000));
        assertEquals(16, UMath.trailingZeros((short) 0));
        assertEquals(16, UMath.countOnes((short) -1));
        assertEquals((short) 0x3412, UMath.reverseBytes((short) 0x1234));
        assertEquals((short) 0x8001, UMath.rotateRight((short) 0x0003, 1));
        assertEquals((short) 0x0003, UMath.rotateLeft((short) 0x8001, 1));
        assertEquals((short) 0x4E00, UMath.reverseBits((short) 0x0072));
    }

    @Test
    void unsignedFloatAndDoubleExactRounding() {
        assertEquals(0x1.0p63, UMath.toUnsignedDouble(Long.MIN_VALUE));
        assertEquals(0x1.0p64, UMath.toUnsignedDouble(-1L));
        // Halfway between 2^64 - 2048 and 2^64 rounds to even 2^64; 1 below rounds down.
        assertEquals(0x1.0p64, UMath.toUnsignedDouble(-1024L));
        assertEquals(0x1.fffffffffffffp63, UMath.toUnsignedDouble(-1025L));
        assertEquals(0x1.0p63, UMath.toUnsignedDouble(Long.MIN_VALUE + 1023L));
        assertEquals(0x1.0p63f, UMath.toUnsignedFloat(Long.MIN_VALUE));
        assertEquals(0x1.0p64f, UMath.toUnsignedFloat(-1L));
        assertEquals(4294967295.0, UMath.toUnsignedDouble(-1));
        assertEquals(255, UMath.toUnsignedInt((byte) -1));
        assertEquals(65535, UMath.toUnsignedInt((short) -1));
        assertEquals(0xFFFF_FFFFL, UMath.toUnsignedLong(-1));
    }

    @Test
    void byteArrayAndByteBufferEndiannessPreserveState() {
        byte[] arr = new byte[20];
        UMath.writeU16BE(arr, 1, (short) 0xABCD);
        assertEquals((short) 0xABCD, UMath.readU16BE(arr, 1));
        assertEquals((short) 0xCDAB, UMath.readU16LE(arr, 1));

        UMath.writeU32LE(arr, 3, 0xDEADBEEF);
        assertEquals(0xDEADBEEF, UMath.readU32LE(arr, 3));
        assertEquals(0xEFBEADDE, UMath.readU32BE(arr, 3));

        UMath.writeU64BE(arr, 7, 0x0102030405060708L);
        assertEquals(0x0102030405060708L, UMath.readU64BE(arr, 7));
        assertEquals(0x0807060504030201L, UMath.readU64LE(arr, 7));

        assertThrows(IndexOutOfBoundsException.class, () -> UMath.readU64BE(arr, 13));
        assertThrows(IndexOutOfBoundsException.class, () -> UMath.writeU32LE(arr, -1, 0));

        for (ByteOrder order : new ByteOrder[] {ByteOrder.BIG_ENDIAN, ByteOrder.LITTLE_ENDIAN}) {
            ByteBuffer bb = ByteBuffer.allocate(32).order(order);
            bb.position(5);
            bb.limit(29);
            UMath.writeU16BE(bb, 6, (short) 0x8001);
            UMath.writeU16LE(bb, 8, (short) 0x8001);
            UMath.writeU32BE(bb, 10, 0xCAFEBABE);
            UMath.writeU32LE(bb, 14, 0xCAFEBABE);
            UMath.writeU64BE(bb, 18, 0xFEDCBA9876543210L);
            assertEquals((short) 0x8001, UMath.readU16BE(bb, 6));
            assertEquals((short) 0x8001, UMath.readU16LE(bb, 8));
            assertEquals(0xCAFEBABE, UMath.readU32BE(bb, 10));
            assertEquals(0xCAFEBABE, UMath.readU32LE(bb, 14));
            assertEquals(0xFEDCBA9876543210L, UMath.readU64BE(bb, 18));
            UMath.writeU64LE(bb, 18, 0xFEDCBA9876543210L);
            assertEquals(0xFEDCBA9876543210L, UMath.readU64LE(bb, 18));
            assertEquals(5, bb.position());
            assertEquals(29, bb.limit());
            assertEquals(order, bb.order());
        }
    }

    @Test
    void asciiAndHexFormattingAndParsingValidation() {
        byte[] buf = new byte[32];
        assertEquals(3, UMath.writeAscii(buf, 0, (byte) -1));
        assertEquals("255", new String(buf, 0, 3, StandardCharsets.US_ASCII));
        assertEquals(5, UMath.writeAscii(buf, 0, (short) -1));
        assertEquals("65535", new String(buf, 0, 5, StandardCharsets.US_ASCII));
        assertEquals(10, UMath.writeAscii(buf, 0, -1));
        assertEquals("4294967295", new String(buf, 0, 10, StandardCharsets.US_ASCII));
        assertEquals(20, UMath.writeAscii(buf, 0, -1L));
        assertEquals("18446744073709551615", new String(buf, 0, 20, StandardCharsets.US_ASCII));

        assertEquals("0f", UMath.toFixedHex((byte) 0x0F));
        assertEquals("00ff", UMath.toFixedHex((short) 0x00FF));
        assertEquals("0000cafe", UMath.toFixedHex(0xCAFE));
        assertEquals("00000000deadbeef", UMath.toFixedHex(0xDEADBEEFL));

        assertEquals(16, UMath.writeFixedHexAscii(buf, 2, 0x0123456789ABCDEFL));
        assertEquals("0123456789abcdef", new String(buf, 2, 16, StandardCharsets.US_ASCII));

        assertThrows(NumberFormatException.class, () -> UMath.parseU8("256"));
        assertThrows(NumberFormatException.class, () -> UMath.parseU16("65536"));
        assertThrows(NumberFormatException.class, () -> UMath.parseU32("-1"));
        assertThrows(NumberFormatException.class, () -> UMath.parseU64("+"));
        assertThrows(NumberFormatException.class, () -> UMath.parseU64(""));
        assertThrows(NumberFormatException.class, () -> UMath.parseU64("18446744073709551616"));
        assertThrows(IndexOutOfBoundsException.class, () -> UMath.parseU32("123", 2, 1, 10));
        assertThrows(NumberFormatException.class, () -> UMath.parseU32("123", 1));
        assertThrows(NumberFormatException.class, () -> UMath.parseU32("123", 37));
        assertThrows(IndexOutOfBoundsException.class, () -> UMath.writeAscii(new byte[2], 0, (byte) 100));
    }

    @Test
    void clampValidation() {
        assertEquals((byte) 10, UMath.clamp((byte) 5, (byte) 10, (byte) 200));
        assertEquals((byte) 200, UMath.clamp((byte) 250, (byte) 10, (byte) 200));
        assertThrows(IllegalArgumentException.class, () -> UMath.clamp((byte) 5, (byte) 200, (byte) 10));
        assertThrows(IllegalArgumentException.class, () -> UMath.clamp(5, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> UMath.clamp(5L, -1L, 10L));
    }
}
