// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Shared text operations for primitive values and the limbs of a U128. */
final class UText {
    static final int DECIMAL_GROUP_DIGITS = 19;

    private static final boolean BIG_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN;
    private static final byte[] DIGITS = "0123456789abcdefghijklmnopqrstuvwxyz".getBytes(StandardCharsets.ISO_8859_1);
    private static final short[] DECIMAL_PAIRS = digitPairs(10);
    private static final short[] HEX_PAIRS = digitPairs(16);
    private static final @Unsigned long[] POWERS_OF_TEN = new long[DECIMAL_GROUP_DIGITS + 1];
    private static final byte[] ASCII_DIGITS = new byte[128];
    // Unsigned 2^64 - 1 has this prefix followed by the digit 5.
    private static final long U64_DEC_LIMIT = 1_844_674_407_370_955_161L;

    static {
        POWERS_OF_TEN[0] = 1L;
        for (int i = 1; i < POWERS_OF_TEN.length; i++) {
            POWERS_OF_TEN[i] = POWERS_OF_TEN[i - 1] * 10L;
        }
        Arrays.fill(ASCII_DIGITS, (byte) -1);
        for (int c = '0'; c <= '9'; c++) {
            ASCII_DIGITS[c] = (byte) (c - '0');
        }
        for (int c = 'A'; c <= 'Z'; c++) {
            ASCII_DIGITS[c] = (byte) (10 + c - 'A');
        }
        for (int c = 'a'; c <= 'z'; c++) {
            ASCII_DIGITS[c] = (byte) (10 + c - 'a');
        }
    }

    static final @Unsigned long TEN_POW_19 = POWERS_OF_TEN[DECIMAL_GROUP_DIGITS];

    private UText() {}

    private static short[] digitPairs(int radix) {
        short[] pairs = new short[radix * radix];
        for (int i = 0; i < pairs.length; i++) {
            int high = DIGITS[i / radix] & 0xFF;
            int low = DIGITS[i % radix] & 0xFF;
            pairs[i] = (short) (BIG_ENDIAN ? ((high << 8) | low) : (high | (low << 8)));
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

    private static int parseDecimalDigit(char c, int index) {
        int d = c - '0';
        if (d >= 0 && d <= 9) {
            return d;
        }
        return parseUnicodeDigit(c, index, 10);
    }

    private static int parseDigit(char c, int index, int radix) {
        if (c < 128) {
            int d = ASCII_DIGITS[c];
            if (d >= 0 && d < radix) {
                return d;
            }
            throw new NumberFormatException("Invalid digit at index " + index + " for radix " + radix);
        }
        return parseUnicodeDigit(c, index, radix);
    }

    private static int parseUnicodeDigit(char c, int index, int radix) {
        int digit = Character.digit(c, radix);
        if (digit < 0) {
            throw new NumberFormatException("Invalid digit at index " + index + " for radix " + radix);
        }
        return digit;
    }

    static int skipLeadingZeros(CharSequence s, int first, int end) {
        while (first < end - 1 && s.charAt(first) == '0') {
            first++;
        }
        return first;
    }

    static @Unsigned int parseUnsignedInt(CharSequence s, int begin, int end, int radix) {
        int first = firstDigitIndex(s, begin, end, radix);
        if (radix == 10) {
            if (end - first > 10) {
                first = skipLeadingZeros(s, first, end);
            }
            // Ten decimal digits always fit in a long. Check the width just once.
            if (end - first <= 10) {
                long value = parseDecimalGroup(s, first, end);
                if ((value >>> Integer.SIZE) != 0L) {
                    throw new NumberFormatException("Value exceeds unsigned int range");
                }
                return (int) value;
            }
        } else if (fitsInBits(end - first, radix, Integer.SIZE)) {
            return (int) parseRadixGroup(s, first, end, radix);
        }
        return parseCheckedInt(s, first, end, radix);
    }

    private static @Unsigned int parseCheckedInt(CharSequence s, int first, int end, int radix) {
        long value = 0L;
        for (int i = first; i < end; i++) {
            value = value * radix + parseDigit(s.charAt(i), i, radix);
            if ((value >>> Integer.SIZE) != 0L) {
                throw new NumberFormatException("Value exceeds unsigned int range");
            }
        }
        return (int) value;
    }

    static @Unsigned long parseUnsignedLong(CharSequence s, int begin, int end, int radix) {
        int first = firstDigitIndex(s, begin, end, radix);
        if (radix == 10) {
            return parseDecimalLong(s, first, end);
        }
        if (fitsInBits(end - first, radix, Long.SIZE)) {
            return parseRadixGroup(s, first, end, radix);
        }
        return parseCheckedLong(s, first, end, radix);
    }

    private static boolean fitsInBits(int length, int radix, int bits) {
        // A digit needs at most ceil(log2(radix)) bits. Widen before multiplying.
        int bitsPerDigit = Integer.SIZE - Integer.numberOfLeadingZeros(radix - 1);
        return (long) length * bitsPerDigit <= bits;
    }

    private static @Unsigned long parseDecimalLong(CharSequence s, int first, int end) {
        if (end - first > DECIMAL_GROUP_DIGITS + 1) {
            first = skipLeadingZeros(s, first, end);
            if (end - first > DECIMAL_GROUP_DIGITS + 1) {
                return parseCheckedLong(s, first, end, 10);
            }
        }
        if (end - first <= DECIMAL_GROUP_DIGITS) {
            return parseDecimalGroup(s, first, end);
        }
        @Unsigned long prefix = parseDecimalGroup(s, first, end - 1);
        int digit = parseDecimalDigit(s.charAt(end - 1), end - 1);
        if (UMath.gt(prefix, U64_DEC_LIMIT) || (prefix == U64_DEC_LIMIT && digit > 5)) {
            throw new NumberFormatException("Value exceeds unsigned long range");
        }
        return prefix * 10L + digit;
    }

    // Check each digit on longer inputs, which may include non-ASCII leading zeros.
    private static @Unsigned long parseCheckedLong(CharSequence s, int first, int end, int radix) {
        @Unsigned long limit = UMath.div(-1L, radix);
        int lastDigit = (int) (-1L - limit * radix);
        @Unsigned long result = 0L;
        for (int i = first; i < end; i++) {
            int digit = parseDigit(s.charAt(i), i, radix);
            if (UMath.gt(result, limit) || (result == limit && digit > lastDigit)) {
                throw new NumberFormatException("Value exceeds unsigned long range");
            }
            result = result * radix + digit;
        }
        return result;
    }

    // Callers bound each group to one limb. Specialize only the digit loops for String.
    private static @Unsigned long parseDecimalGroup(String s, int begin, int end) {
        @Unsigned long value = 0L;
        for (int i = begin; i < end; i++) {
            value = value * 10L + parseDecimalDigit(s.charAt(i), i);
        }
        return value;
    }

    static @Unsigned long parseDecimalGroup(CharSequence s, int begin, int end) {
        if (s instanceof String) {
            return parseDecimalGroup((String) s, begin, end);
        }
        @Unsigned long value = 0L;
        for (int i = begin; i < end; i++) {
            value = value * 10L + parseDecimalDigit(s.charAt(i), i);
        }
        return value;
    }

    private static @Unsigned long parseRadixGroup(String s, int begin, int end, int radix) {
        @Unsigned long value = 0L;
        for (int i = begin; i < end; i++) {
            value = value * radix + parseDigit(s.charAt(i), i, radix);
        }
        return value;
    }

    static @Unsigned long parseRadixGroup(CharSequence s, int begin, int end, int radix) {
        if (s instanceof String) {
            return parseRadixGroup((String) s, begin, end, radix);
        }
        @Unsigned long value = 0L;
        for (int i = begin; i < end; i++) {
            value = value * radix + parseDigit(s.charAt(i), i, radix);
        }
        return value;
    }

    static int decimalLength(@Unsigned int bits) {
        // For e in [0, 31], floor(e * 1233 / 4096) equals floor(e * log10(2)).
        int exponent = Integer.SIZE - 1 - Integer.numberOfLeadingZeros(bits | 1);
        int digits = 1 + ((exponent * 1233) >>> 12);
        return UMath.ge(bits & 0xFFFF_FFFFL, POWERS_OF_TEN[digits]) ? digits + 1 : digits;
    }

    static int decimalLength(@Unsigned long bits) {
        // For e in [0, 63], floor(e * 1233 / 4096) equals floor(e * log10(2)).
        int exponent = Long.SIZE - 1 - Long.numberOfLeadingZeros(bits | 1L);
        int digits = 1 + ((exponent * 1233) >>> 12);
        return UMath.ge(bits, POWERS_OF_TEN[digits]) ? digits + 1 : digits;
    }

    static int writeDecimal(byte[] dst, int off, @Unsigned long value, int length) {
        UMath.checkBounds(dst.length, off, length);
        writeDecimalDigits(dst, off, value, length);
        return length;
    }

    private static void writeFourDigits(byte[] dst, int off, int fourDigits) {
        int hi2 = (fourDigits * 5243) >>> 19;
        int lo2 = fourDigits - hi2 * 100;
        int pHi = DECIMAL_PAIRS[hi2] & 0xFFFF;
        int pLo = DECIMAL_PAIRS[lo2] & 0xFFFF;
        int quad = BIG_ENDIAN ? ((pHi << 16) | pLo) : (pHi | (pLo << 16));
        UIntrinsics.writeU32NE(dst, off, quad);
    }

    /** Writes exactly length digits, including leading zeros, to a checked range. */
    static void writeDecimalDigits(byte[] dst, int off, @Unsigned long value, int length) {
        int pos = off + length;
        while (pos - off >= 8) {
            // 100,000,000 = 256 * 390,625. Shifting first keeps the dividend signed and non-negative.
            long quotient = (value >>> 8) / 390_625L;
            int chunk = (int) (value - quotient * 100_000_000L);
            int hi4 = (int) ((chunk * 1_759_218_605L) >>> 44);
            int lo4 = chunk - hi4 * 10_000;
            pos -= 8;
            writeFourDigits(dst, pos, hi4);
            writeFourDigits(dst, pos + 4, lo4);
            value = quotient;
        }
        int rest = (int) value;
        if (pos - off >= 4) {
            int q = (int) ((rest * 1_759_218_605L) >>> 44);
            pos -= 4;
            writeFourDigits(dst, pos, rest - q * 10_000);
            rest = q;
        }
        if (pos - off >= 2) {
            int q = (rest * 5243) >>> 19;
            pos -= 2;
            UIntrinsics.writeU16NE(dst, pos, DECIMAL_PAIRS[rest - q * 100]);
            rest = q;
        }
        if (pos > off) {
            dst[off] = (byte) ('0' + rest);
        }
    }

    /** Writes a multiple of eight binary digits to a checked range, including leading zeros. */
    static void writeBinaryDigits(byte[] dst, int off, @Unsigned long bits, int length) {
        for (int pos = off + length; pos > off; pos -= 8) {
            // Copies nine bits apart put bits 7..0 at the top of successive little-endian bytes.
            long spread = (bits & 0xFFL) * 0x8040_2010_0804_0201L;
            long digits = ((spread >>> 7) & 0x0101_0101_0101_0101L) | 0x3030_3030_3030_3030L;
            UMath.writeU64LE(dst, pos - 8, digits);
            bits >>>= 8;
        }
    }

    private static @Unsigned long hex8Bytes(@Unsigned int x) {
        long v = x & 0xFFFF_FFFFL;
        v = ((v << 16) | v) & 0x0000_FFFF_0000_FFFFL;
        v = ((v << 8) | v) & 0x00FF_00FF_00FF_00FFL;
        v = ((v << 4) | v) & 0x0F0F_0F0F_0F0F_0F0FL;
        long mask = ((v + 0x0606_0606_0606_0606L) & 0x1010_1010_1010_1010L) >>> 4;
        return v + 0x3030_3030_3030_3030L + (mask * 39L);
    }

    static String fixedHexString(@Unsigned long bits, int digits) {
        byte[] ascii = new byte[digits];
        writeHexDigits(ascii, 0, bits, digits);
        return new String(ascii, StandardCharsets.ISO_8859_1);
    }

    static int writeFixedHex(byte[] dst, int off, @Unsigned long bits, int digits) {
        UMath.checkBounds(dst.length, off, digits);
        writeHexDigits(dst, off, bits, digits);
        return digits;
    }

    /** Writes one primitive width (2, 4, 8 or 16 digits) to a checked range. */
    static void writeHexDigits(byte[] dst, int off, @Unsigned long bits, int digits) {
        if (digits >= 8) {
            if (digits == 16) {
                UMath.writeU64BE(dst, off, hex8Bytes((int) (bits >>> 32)));
                off += Long.BYTES;
            }
            UMath.writeU64BE(dst, off, hex8Bytes((int) bits));
            return;
        }
        if (digits == 4) {
            UIntrinsics.writeU16NE(dst, off, HEX_PAIRS[((int) bits >>> 8) & 0xFF]);
            off += Short.BYTES;
        }
        UIntrinsics.writeU16NE(dst, off, HEX_PAIRS[(int) bits & 0xFF]);
    }
}
