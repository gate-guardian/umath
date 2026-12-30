// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Shared text operations for primitive values and the limbs of a U128. */
final class UText {
    private static final boolean BIG_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN;
    private static final byte[] DIGITS = "0123456789abcdefghijklmnopqrstuvwxyz".getBytes(StandardCharsets.ISO_8859_1);
    private static final short[] DECIMAL_PAIRS = digitPairs(10);
    private static final short[] HEX_PAIRS = digitPairs(16);
    private static final long[] POWERS_OF_TEN = new long[20];
    private static final byte[] ASCII_DIGITS = new byte[128];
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

    static final long TEN_POW_19 = POWERS_OF_TEN[19];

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

    static int parseDecimalDigit(char c, int index) {
        int d = c - '0';
        if (d >= 0 && d <= 9) {
            return d;
        }
        return parseUnicodeDigit(c, index, 10);
    }

    static int parseDigit(char c, int index, int radix) {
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

    static int parseUnsignedInt(CharSequence s, int begin, int end, int radix) {
        int first = firstDigitIndex(s, begin, end, radix);
        if (radix == 10) {
            if (s instanceof String) {
                return parseDecimalIntString((String) s, first, end);
            }
            return parseDecimalIntSeq(s, first, end);
        }
        if (s instanceof String) {
            return parseRadixIntString((String) s, first, end, radix);
        }
        return parseRadixIntSeq(s, first, end, radix);
    }

    private static int parseDecimalIntString(String s, int first, int end) {
        if (end - first > 9) {
            while (first < end - 1 && s.charAt(first) == '0') {
                first++;
            }
        }
        int len = end - first;
        if (len <= 9) {
            int result = 0;
            for (int i = first; i < end; i++) {
                result = result * 10 + parseDecimalDigit(s.charAt(i), i);
            }
            return result;
        }
        if (len == 10) {
            long result = 0L;
            for (int i = first; i < end; i++) {
                result = result * 10L + parseDecimalDigit(s.charAt(i), i);
            }
            if ((result & ~0xFFFF_FFFFL) != 0L) {
                throw new NumberFormatException("Value exceeds unsigned int range");
            }
            return (int) result;
        }
        return parseDecimalIntSlow(s, first, end);
    }

    private static int parseDecimalIntSeq(CharSequence s, int first, int end) {
        if (end - first > 9) {
            while (first < end - 1 && s.charAt(first) == '0') {
                first++;
            }
        }
        int len = end - first;
        if (len <= 9) {
            int result = 0;
            for (int i = first; i < end; i++) {
                result = result * 10 + parseDecimalDigit(s.charAt(i), i);
            }
            return result;
        }
        if (len == 10) {
            long result = 0L;
            for (int i = first; i < end; i++) {
                result = result * 10L + parseDecimalDigit(s.charAt(i), i);
            }
            if ((result & ~0xFFFF_FFFFL) != 0L) {
                throw new NumberFormatException("Value exceeds unsigned int range");
            }
            return (int) result;
        }
        return parseDecimalIntSlow(s, first, end);
    }

    private static int parseDecimalIntSlow(CharSequence s, int first, int end) {
        long result = 0L;
        for (int i = first; i < end; i++) {
            result = result * 10L + parseDecimalDigit(s.charAt(i), i);
            if (result > 0xFFFF_FFFFL) {
                throw new NumberFormatException("Value exceeds unsigned int range");
            }
        }
        return (int) result;
    }

    private static int parseRadixIntString(String s, int first, int end, int radix) {
        long result = 0L;
        for (int i = first; i < end; i++) {
            result = result * radix + parseDigit(s.charAt(i), i, radix);
            if (result > 0xFFFF_FFFFL) {
                throw new NumberFormatException("Value exceeds unsigned int range");
            }
        }
        return (int) result;
    }

    private static int parseRadixIntSeq(CharSequence s, int first, int end, int radix) {
        long result = 0L;
        for (int i = first; i < end; i++) {
            result = result * radix + parseDigit(s.charAt(i), i, radix);
            if (result > 0xFFFF_FFFFL) {
                throw new NumberFormatException("Value exceeds unsigned int range");
            }
        }
        return (int) result;
    }

    static long parseUnsignedLong(CharSequence s, int begin, int end, int radix) {
        int first = firstDigitIndex(s, begin, end, radix);
        if (radix == 10) {
            if (s instanceof String) {
                return parseDecimalLongString((String) s, first, end);
            }
            return parseDecimalLongSeq(s, first, end);
        }
        if (s instanceof String) {
            return parseRadixLongString((String) s, first, end, radix);
        }
        return parseRadixLongSeq(s, first, end, radix);
    }

    private static long parseDecimalLongString(String s, int first, int end) {
        if (end - first > 19) {
            while (first < end - 1 && s.charAt(first) == '0') {
                first++;
            }
        }
        int len = end - first;
        if (len <= 19) {
            long result = 0L;
            for (int i = first; i < end; i++) {
                result = result * 10L + parseDecimalDigit(s.charAt(i), i);
            }
            return result;
        }
        if (len == 20) {
            long result = 0L;
            int last = end - 1;
            for (int i = first; i < last; i++) {
                result = result * 10L + parseDecimalDigit(s.charAt(i), i);
            }
            int digit = parseDecimalDigit(s.charAt(last), last);
            if (UMath.gt(result, U64_DEC_LIMIT) || (result == U64_DEC_LIMIT && digit > 5)) {
                throw new NumberFormatException("Value exceeds unsigned long range");
            }
            return result * 10L + digit;
        }
        return parseDecimalLongSlow(s, first, end);
    }

    private static long parseDecimalLongSeq(CharSequence s, int first, int end) {
        if (end - first > 19) {
            while (first < end - 1 && s.charAt(first) == '0') {
                first++;
            }
        }
        int len = end - first;
        if (len <= 19) {
            long result = 0L;
            for (int i = first; i < end; i++) {
                result = result * 10L + parseDecimalDigit(s.charAt(i), i);
            }
            return result;
        }
        if (len == 20) {
            long result = 0L;
            int last = end - 1;
            for (int i = first; i < last; i++) {
                result = result * 10L + parseDecimalDigit(s.charAt(i), i);
            }
            int digit = parseDecimalDigit(s.charAt(last), last);
            if (UMath.gt(result, U64_DEC_LIMIT) || (result == U64_DEC_LIMIT && digit > 5)) {
                throw new NumberFormatException("Value exceeds unsigned long range");
            }
            return result * 10L + digit;
        }
        return parseDecimalLongSlow(s, first, end);
    }

    private static long parseDecimalLongSlow(CharSequence s, int first, int end) {
        long result = 0L;
        for (int i = first; i < end; i++) {
            int digit = parseDecimalDigit(s.charAt(i), i);
            if (UMath.gt(result, U64_DEC_LIMIT) || (result == U64_DEC_LIMIT && digit > 5)) {
                throw new NumberFormatException("Value exceeds unsigned long range");
            }
            result = result * 10L + digit;
        }
        return result;
    }

    private static long parseRadixLongString(String s, int first, int end, int radix) {
        long limit = UMath.div(-1L, radix);
        int lastDigit = (int) (-1L - limit * radix);
        long result = 0L;
        for (int i = first; i < end; i++) {
            int digit = parseDigit(s.charAt(i), i, radix);
            if (UMath.gt(result, limit) || (result == limit && digit > lastDigit)) {
                throw new NumberFormatException("Value exceeds unsigned long range");
            }
            result = result * radix + digit;
        }
        return result;
    }

    private static long parseRadixLongSeq(CharSequence s, int first, int end, int radix) {
        long limit = UMath.div(-1L, radix);
        int lastDigit = (int) (-1L - limit * radix);
        long result = 0L;
        for (int i = first; i < end; i++) {
            int digit = parseDigit(s.charAt(i), i, radix);
            if (UMath.gt(result, limit) || (result == limit && digit > lastDigit)) {
                throw new NumberFormatException("Value exceeds unsigned long range");
            }
            result = result * radix + digit;
        }
        return result;
    }

    static int decimalLength(int bits) {
        // For e in [0, 31], floor(e * 1233 / 4096) equals floor(e * log10(2)).
        int exponent = Integer.SIZE - 1 - Integer.numberOfLeadingZeros(bits | 1);
        int digits = 1 + ((exponent * 1233) >>> 12);
        return UMath.ge(bits & 0xFFFF_FFFFL, POWERS_OF_TEN[digits]) ? digits + 1 : digits;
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

    private static void writeFourDigits(byte[] dst, int off, int fourDigits) {
        int hi2 = (fourDigits * 5243) >>> 19;
        int lo2 = fourDigits - hi2 * 100;
        int pHi = DECIMAL_PAIRS[hi2] & 0xFFFF;
        int pLo = DECIMAL_PAIRS[lo2] & 0xFFFF;
        int quad = BIG_ENDIAN ? ((pHi << 16) | pLo) : (pHi | (pLo << 16));
        UIntrinsics.writeU32NE(dst, off, quad);
    }

    /** Writes exactly length digits, including leading zeros, to a checked range. */
    static void writeDecimalDigits(byte[] dst, int off, long value, int length) {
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

    private static long hex8Bytes(int x) {
        long v = x & 0xFFFF_FFFFL;
        v = ((v << 16) | v) & 0x0000_FFFF_0000_FFFFL;
        v = ((v << 8) | v) & 0x00FF_00FF_00FF_00FFL;
        v = ((v << 4) | v) & 0x0F0F_0F0F_0F0F_0F0FL;
        long mask = ((v + 0x0606_0606_0606_0606L) & 0x1010_1010_1010_1010L) >>> 4;
        return v + 0x3030_3030_3030_3030L + (mask * 39L);
    }

    static String fixedHexString(long bits, int digits) {
        byte[] ascii = new byte[digits];
        writeHexDigits(ascii, 0, bits, digits);
        return new String(ascii, StandardCharsets.ISO_8859_1);
    }

    static int writeFixedHex(byte[] dst, int off, long bits, int digits) {
        UMath.checkBounds(dst.length, off, digits);
        writeHexDigits(dst, off, bits, digits);
        return digits;
    }

    static void writeHexDigits(byte[] dst, int off, long bits, int digits) {
        if (digits == 16) {
            UMath.writeU64BE(dst, off, hex8Bytes((int) (bits >>> 32)));
            UMath.writeU64BE(dst, off + 8, hex8Bytes((int) bits));
            return;
        }
        if (digits == 8) {
            UMath.writeU64BE(dst, off, hex8Bytes((int) bits));
            return;
        }
        if (digits == 4) {
            UIntrinsics.writeU16NE(dst, off, HEX_PAIRS[((int) bits >>> 8) & 0xFF]);
            UIntrinsics.writeU16NE(dst, off + 2, HEX_PAIRS[(int) bits & 0xFF]);
            return;
        }
        if (digits == 2) {
            UIntrinsics.writeU16NE(dst, off, HEX_PAIRS[(int) bits & 0xFF]);
            return;
        }
        for (int i = off + digits - 2; i >= off; i -= 2) {
            UIntrinsics.writeU16NE(dst, i, HEX_PAIRS[(int) bits & 0xFF]);
            bits >>>= 8;
        }
    }
}
