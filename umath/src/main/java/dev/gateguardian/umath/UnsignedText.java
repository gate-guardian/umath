// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import java.nio.charset.StandardCharsets;

/** Shared text operations for primitive values and the limbs of a U128. */
final class UnsignedText {
    private static final byte[] DIGITS = "0123456789abcdefghijklmnopqrstuvwxyz".getBytes(StandardCharsets.US_ASCII);
    private static final short[] DECIMAL_PAIRS = digitPairs(10);
    private static final short[] HEX_PAIRS = digitPairs(16);
    private static final long[] POWERS_OF_TEN = new long[20];

    static {
        POWERS_OF_TEN[0] = 1L;
        for (int i = 1; i < POWERS_OF_TEN.length; i++) {
            POWERS_OF_TEN[i] = POWERS_OF_TEN[i - 1] * 10L;
        }
    }

    static final long TEN_POW_19 = POWERS_OF_TEN[19];

    private UnsignedText() {}

    private static short[] digitPairs(int radix) {
        short[] pairs = new short[radix * radix];
        for (int i = 0; i < pairs.length; i++) {
            pairs[i] = (short) ((DIGITS[i / radix] << 8) | DIGITS[i % radix]);
        }
        return pairs;
    }

    static byte digit(int value) {
        return DIGITS[value];
    }

    static int firstDigitIndex(CharSequence s, int begin, int end, int radix) {
        int length = s.length();
        if (begin < 0 || begin > end || end > length) {
            throw new IndexOutOfBoundsException(
                    "Range [" + begin + ", " + end + ") out of bounds for length " + length);
        }
        if (radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) {
            throw new NumberFormatException("radix " + radix + " out of range");
        }
        if (begin < end && s.charAt(begin) == '+') {
            begin++;
        }
        if (begin == end) {
            throw new NumberFormatException("Missing digits");
        }
        return begin;
    }

    static int parseDigit(CharSequence s, int index, int radix) {
        int digit = Character.digit(s.charAt(index), radix);
        if (digit < 0) {
            throw new NumberFormatException("Invalid digit at index " + index + " for radix " + radix);
        }
        return digit;
    }

    static int decimalLength(long bits) {
        // For e in [0, 63], floor(e * 1233 / 4096) equals floor(e * log10(2)).
        int exponent = Long.SIZE - 1 - Long.numberOfLeadingZeros(bits | 1L);
        int digits = 1 + ((exponent * 1233) >>> 12);
        return UMath.ge(bits, POWERS_OF_TEN[digits]) ? digits + 1 : digits;
    }

    static int writeDecimal(byte[] dst, int off, long value, int length) {
        UMath.checkBounds(dst.length, off, length);
        writeDecimalDigits(dst, off, value, length);
        return length;
    }

    /** Writes exactly length digits, including leading zeros, to a checked range. */
    static void writeDecimalDigits(byte[] dst, int off, long value, int length) {
        int pos = off + length;
        while (pos - off >= 4) {
            // 10,000 = 16 * 625. Shifting first puts the dividend in the signed range.
            long quotient = (value >>> 4) / 625L;
            int group = (int) (value - quotient * 10_000L);
            pos -= 4;
            UMath.writeU16BE(dst, pos, DECIMAL_PAIRS[group / 100]);
            UMath.writeU16BE(dst, pos + 2, DECIMAL_PAIRS[group % 100]);
            value = quotient;
        }
        int rest = (int) value;
        if (pos - off >= 2) {
            pos -= 2;
            UMath.writeU16BE(dst, pos, DECIMAL_PAIRS[rest % 100]);
            rest /= 100;
        }
        if (pos > off) {
            dst[off] = (byte) ('0' + rest);
        }
    }

    static String fixedHexString(long bits, int digits) {
        byte[] ascii = new byte[digits];
        writeHexDigits(ascii, 0, bits, digits);
        return new String(ascii, StandardCharsets.US_ASCII);
    }

    static int writeFixedHex(byte[] dst, int off, long bits, int digits) {
        UMath.checkBounds(dst.length, off, digits);
        writeHexDigits(dst, off, bits, digits);
        return digits;
    }

    static void writeHexDigits(byte[] dst, int off, long bits, int digits) {
        for (int i = off + digits - 2; i >= off; i -= 2) {
            UMath.writeU16BE(dst, i, HEX_PAIRS[(int) bits & 0xFF]);
            bits >>>= 8;
        }
    }
}
