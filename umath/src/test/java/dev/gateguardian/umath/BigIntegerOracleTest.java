// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BigIntegerOracleTest {
    private static final BigInteger MAX_U8 = BigInteger.valueOf(0xFFL);
    private static final BigInteger MAX_U16 = BigInteger.valueOf(0xFFFFL);
    private static final BigInteger MAX_U32 = BigInteger.valueOf(0xFFFF_FFFFL);
    private static final BigInteger MOD_U32 = BigInteger.ONE.shiftLeft(32);
    private static final BigInteger MOD_U64 = BigInteger.ONE.shiftLeft(64);
    private static final BigInteger MAX_U64 = MOD_U64.subtract(BigInteger.ONE);
    private static final BigInteger MOD_U128 = BigInteger.ONE.shiftLeft(128);
    private static final BigInteger MAX_U128 = MOD_U128.subtract(BigInteger.ONE);

    private static final short[] U16_BOUNDARIES = {
        0,
        1,
        2,
        127,
        128,
        255,
        256,
        Short.MAX_VALUE - 1,
        Short.MAX_VALUE,
        Short.MIN_VALUE,
        (short) (Short.MIN_VALUE + 1),
        (short) 0xFFFE,
        (short) 0xFFFF
    };

    private static final int[] U32_BOUNDARIES = {
        0,
        1,
        2,
        127,
        128,
        255,
        256,
        65535,
        65536,
        Integer.MAX_VALUE - 1,
        Integer.MAX_VALUE,
        Integer.MIN_VALUE,
        Integer.MIN_VALUE + 1,
        -2,
        -1
    };

    private static final long[] U64_BOUNDARIES = {
        0L,
        1L,
        2L,
        127L,
        128L,
        255L,
        256L,
        65535L,
        0xFFFF_FFFFL,
        0x1_0000_0000L,
        Long.MAX_VALUE - 1L,
        Long.MAX_VALUE,
        Long.MIN_VALUE,
        Long.MIN_VALUE + 1L,
        -8446744073709551617L,
        -8446744073709551616L,
        -8446744073709551615L,
        -2L,
        -1L
    };

    private static final U128[] U128_BOUNDARIES = {
        U128.ZERO,
        U128.ONE,
        U128.of(2L),
        U128.of(127L),
        U128.of(128L),
        U128.of(255L),
        U128.of(Long.MAX_VALUE),
        U128.fromBits(0L, Long.MIN_VALUE),
        U128.fromBits(0L, -2L),
        U128.fromBits(0L, -1L),
        U128.fromBits(1L, 0L),
        U128.fromBits(1L, 1L),
        U128.fromBits(1L, -1L),
        U128.fromBits(2L, 0L),
        U128.fromBits(Long.MAX_VALUE, -1L),
        U128.fromBits(Long.MIN_VALUE, 0L),
        U128.fromBits(Long.MIN_VALUE, 1L),
        U128.fromBits(Long.MIN_VALUE, -1L),
        U128.fromBits(0xFFFF_FFFF_0000_0000L, 0x1234_5678_9ABC_DEF0L),
        U128.fromBits(0x8AC7_2304_89E8_0000L, 0L), // 10^19 * 2^64
        U128.fromBits(-1L, 0L),
        U128.fromBits(-1L, -2L),
        U128.MAX
    };

    private static BigInteger toBig(byte v) {
        return BigInteger.valueOf(v & 0xFFL);
    }

    private static BigInteger toBig(short v) {
        return BigInteger.valueOf(v & 0xFFFFL);
    }

    private static BigInteger toBig(int v) {
        return BigInteger.valueOf(v & 0xFFFF_FFFFL);
    }

    private static BigInteger toBig(long v) {
        return v >= 0L ? BigInteger.valueOf(v) : BigInteger.valueOf(v).add(MOD_U64);
    }

    private static BigInteger toBig(U128 v) {
        return toBig(v.highBits()).shiftLeft(64).add(toBig(v.lowBits()));
    }

    private static U128 fromBigU128(BigInteger b) {
        return U128.fromBits(b.shiftRight(64).longValue(), b.longValue());
    }

    @Test
    void integerRootsAndLogsAroundPowersAndSquares() {
        for (BigInteger base : new BigInteger[] {BigInteger.valueOf(2), BigInteger.TEN}) {
            for (BigInteger power = BigInteger.ONE; power.bitLength() <= 128; power = power.multiply(base)) {
                verifyNeighbors(power);
            }
        }
        verifyNeighbors(MAX_U32.pow(2));
        verifyNeighbors(MAX_U64.pow(2));
        verifyIntegerFunctions(MAX_U64.subtract(BigInteger.ONE).shiftLeft(64));
        verifyIntegerFunctions(MAX_U64);
        verifyIntegerFunctions(MAX_U128);

        Random rng = new Random(0x5EED_5A17L);
        for (int i = 0; i < 10_000; i++) {
            verifyNeighbors(new BigInteger(1 + rng.nextInt(64), rng).pow(2));
            verifyIntegerFunctions(new BigInteger(128, rng));
        }
    }

    private static void verifyNeighbors(BigInteger n) {
        if (n.signum() > 0) {
            verifyIntegerFunctions(n.subtract(BigInteger.ONE));
        }
        verifyIntegerFunctions(n);
        verifyIntegerFunctions(n.add(BigInteger.ONE));
    }

    private static void verifyIntegerFunctions(BigInteger n) {
        U128 value = fromBigU128(n);
        BigInteger root = toBig(value.sqrt());
        assertTrue(root.pow(2).compareTo(n) <= 0);
        assertTrue(root.add(BigInteger.ONE).pow(2).compareTo(n) > 0);
        if (n.signum() == 0) {
            return;
        }
        int log2 = n.bitLength() - 1;
        int log10 = n.toString().length() - 1;
        assertEquals(log2, value.log2());
        assertEquals(log10, value.log10());
        if (n.bitLength() <= 64) {
            assertEquals(root.longValue(), UMath.sqrt(n.longValue()));
            assertEquals(log2, UMath.log2(n.longValue()));
            assertEquals(log10, UMath.log10(n.longValue()));
        }
        if (n.bitLength() <= 32) {
            assertEquals(root.intValue(), UMath.sqrt(n.intValue()));
            assertEquals(log2, UMath.log2(n.intValue()));
            assertEquals(log10, UMath.log10(n.intValue()));
        }
        if (n.bitLength() <= 16) {
            assertEquals(root.shortValue(), UMath.sqrt(n.shortValue()));
            assertEquals(log2, UMath.log2(n.shortValue()));
            assertEquals(log10, UMath.log10(n.shortValue()));
        }
        if (n.bitLength() <= 8) {
            assertEquals(root.byteValue(), UMath.sqrt(n.byteValue()));
            assertEquals(log2, UMath.log2(n.byteValue()));
            assertEquals(log10, UMath.log10(n.byteValue()));
        }
    }

    @Test
    void u8AllPairs() {
        for (int a = 0; a <= 255; a++) {
            for (int b = 0; b <= 255; b++) {
                verifyU8Pair((byte) a, (byte) b);
            }
        }
    }

    private static void verifyU8Pair(byte a, byte b) {
        BigInteger ba = toBig(a);
        BigInteger bb = toBig(b);
        BigInteger sum = ba.add(bb);
        BigInteger diff = ba.subtract(bb);
        BigInteger prod = ba.multiply(bb);

        BigInteger shifted = ba.add(BigInteger.valueOf(b));
        assertEquals(
                U8.fromBits(shifted.max(BigInteger.ZERO).min(MAX_U8).byteValue()),
                U8.fromBits(a).offsetSaturated(b));
        assertEquals(
                shifted.signum() < 0 || shifted.bitLength() > 8
                        ? Optional.empty()
                        : Optional.of(U8.fromBits(shifted.byteValue())),
                U8.fromBits(a).tryOffset(b));
        assertEquals(
                diff.intValue(), U8.fromBits(a).trySignedDiff(U8.fromBits(b)).getAsInt());

        assertEquals(sum.byteValue(), UMath.add(a, b));
        assertEquals(diff.byteValue(), UMath.sub(a, b));
        assertEquals(prod.byteValue(), UMath.mul(a, b));

        assertEquals(sum.min(MAX_U8).byteValue(), UMath.addSaturated(a, b));
        assertEquals(diff.max(BigInteger.ZERO).byteValue(), UMath.subSaturated(a, b));
        assertEquals(prod.min(MAX_U8).byteValue(), UMath.mulSaturated(a, b));

        assertEquals(sum.compareTo(MAX_U8) > 0 ? -1 : sum.intValue(), UMath.checkedAdd(a, b));
        assertEquals(diff.signum() < 0 ? -1 : diff.intValue(), UMath.checkedSub(a, b));
        assertEquals(prod.compareTo(MAX_U8) > 0 ? -1 : prod.intValue(), UMath.checkedMul(a, b));

        assertEquals(sum.compareTo(MAX_U8) > 0, UMath.addOverflows(a, b));
        assertEquals(diff.signum() < 0, UMath.subUnderflows(a, b));
        assertEquals(prod.compareTo(MAX_U8) > 0, UMath.mulOverflows(a, b));
        assertEquals(prod.shortValue(), UMath.mulFull(a, b));

        assertEquals(ba.compareTo(bb), Integer.signum(UMath.compare(a, b)));
        assertEquals(ba.compareTo(bb) < 0, UMath.lt(a, b));
        assertEquals(ba.compareTo(bb) <= 0, UMath.le(a, b));
        assertEquals(ba.compareTo(bb) > 0, UMath.gt(a, b));
        assertEquals(ba.compareTo(bb) >= 0, UMath.ge(a, b));
        assertEquals(ba.min(bb).byteValue(), UMath.min(a, b));
        assertEquals(ba.max(bb).byteValue(), UMath.max(a, b));
        assertEquals(diff.abs().byteValue(), UMath.absDiff(a, b));
        assertEquals(sum.shiftRight(1).byteValue(), UMath.midpoint(a, b));

        if (b != 0) {
            BigInteger[] qr = ba.divideAndRemainder(bb);
            assertEquals(qr[1].signum() == 0, UMath.isMultipleOf(a, b));
            assertEquals(qr[0].byteValue(), UMath.div(a, b));
            assertEquals(qr[1].byteValue(), UMath.rem(a, b));
            BigInteger ceil = qr[1].signum() == 0 ? qr[0] : qr[0].add(BigInteger.ONE);
            assertEquals(ceil.byteValue(), UMath.ceilDiv(a, b));
        }
    }

    @Test
    void u16BoundaryMatrixAndRandomOracle() {
        for (short a : U16_BOUNDARIES) {
            for (short b : U16_BOUNDARIES) {
                verifyU16Pair(a, b);
            }
        }
        Random rng = new Random(0x5EED_0016L);
        for (int i = 0; i < 100_000; i++) {
            verifyU16Pair((short) rng.nextInt(), (short) rng.nextInt());
        }
    }

    private static void verifyU16Pair(short a, short b) {
        BigInteger ba = toBig(a);
        BigInteger bb = toBig(b);
        BigInteger sum = ba.add(bb);
        BigInteger diff = ba.subtract(bb);
        BigInteger prod = ba.multiply(bb);

        BigInteger shifted = ba.add(BigInteger.valueOf(b));
        assertEquals(
                U16.fromBits(shifted.max(BigInteger.ZERO).min(MAX_U16).shortValue()),
                U16.fromBits(a).offsetSaturated(b));
        assertEquals(
                shifted.signum() < 0 || shifted.bitLength() > 16
                        ? Optional.empty()
                        : Optional.of(U16.fromBits(shifted.shortValue())),
                U16.fromBits(a).tryOffset(b));
        assertEquals(
                diff.intValue(), U16.fromBits(a).trySignedDiff(U16.fromBits(b)).getAsInt());

        assertEquals(sum.shortValue(), UMath.add(a, b));
        assertEquals(diff.shortValue(), UMath.sub(a, b));
        assertEquals(prod.shortValue(), UMath.mul(a, b));

        assertEquals(sum.min(MAX_U16).shortValue(), UMath.addSaturated(a, b));
        assertEquals(diff.max(BigInteger.ZERO).shortValue(), UMath.subSaturated(a, b));
        assertEquals(prod.min(MAX_U16).shortValue(), UMath.mulSaturated(a, b));

        assertEquals(sum.compareTo(MAX_U16) > 0 ? -1 : sum.intValue(), UMath.checkedAdd(a, b));
        assertEquals(diff.signum() < 0 ? -1 : diff.intValue(), UMath.checkedSub(a, b));
        assertEquals(prod.compareTo(MAX_U16) > 0 ? -1 : prod.intValue(), UMath.checkedMul(a, b));
        assertEquals(prod.intValue(), UMath.mulFull(a, b));

        assertEquals(ba.compareTo(bb), Integer.signum(UMath.compare(a, b)));
        assertEquals(diff.abs().shortValue(), UMath.absDiff(a, b));
        assertEquals(sum.shiftRight(1).shortValue(), UMath.midpoint(a, b));

        if (b != 0) {
            BigInteger[] qr = ba.divideAndRemainder(bb);
            assertEquals(qr[1].signum() == 0, UMath.isMultipleOf(a, b));
            assertEquals(qr[0].shortValue(), UMath.div(a, b));
            assertEquals(qr[1].shortValue(), UMath.rem(a, b));
            BigInteger ceil = qr[1].signum() == 0 ? qr[0] : qr[0].add(BigInteger.ONE);
            assertEquals(ceil.shortValue(), UMath.ceilDiv(a, b));
        }
    }

    @Test
    void u32BoundaryMatrixAndRandomOracle() {
        for (int a : U32_BOUNDARIES) {
            for (int b : U32_BOUNDARIES) {
                verifyU32Pair(a, b);
            }
        }
        Random rng = new Random(0x5EED_0032L);
        for (int i = 0; i < 100_000; i++) {
            verifyU32Pair(rng.nextInt(), rng.nextInt());
        }
    }

    private static void verifyU32Pair(int a, int b) {
        BigInteger ba = toBig(a);
        BigInteger bb = toBig(b);
        BigInteger sum = ba.add(bb);
        BigInteger diff = ba.subtract(bb);
        BigInteger prod = ba.multiply(bb);

        BigInteger shifted = ba.add(BigInteger.valueOf(b));
        assertEquals(
                U32.fromBits(shifted.max(BigInteger.ZERO).min(MAX_U32).intValue()),
                U32.fromBits(a).offsetSaturated(b));
        assertEquals(
                shifted.signum() < 0 || shifted.bitLength() > 32
                        ? Optional.empty()
                        : Optional.of(U32.fromBits(shifted.intValue())),
                U32.fromBits(a).tryOffset(b));
        assertEquals(
                diff.bitLength() < 32 ? OptionalInt.of(diff.intValue()) : OptionalInt.empty(),
                U32.fromBits(a).trySignedDiff(U32.fromBits(b)));

        assertEquals(sum.intValue(), UMath.add(a, b));
        assertEquals(diff.intValue(), UMath.sub(a, b));
        assertEquals(prod.intValue(), UMath.mul(a, b));

        assertEquals(sum.min(MAX_U32).intValue(), UMath.addSaturated(a, b));
        assertEquals(diff.max(BigInteger.ZERO).intValue(), UMath.subSaturated(a, b));
        assertEquals(prod.min(MAX_U32).intValue(), UMath.mulSaturated(a, b));

        assertEquals(sum.compareTo(MAX_U32) > 0 ? -1L : sum.longValue(), UMath.checkedAdd(a, b));
        assertEquals(diff.signum() < 0 ? -1L : diff.longValue(), UMath.checkedSub(a, b));
        assertEquals(prod.compareTo(MAX_U32) > 0 ? -1L : prod.longValue(), UMath.checkedMul(a, b));
        assertEquals(prod.longValue(), UMath.mulFull(a, b));
        assertEquals(prod.shiftRight(32).intValue(), UMath.mulHigh(a, b));

        assertEquals(ba.compareTo(bb), Integer.signum(UMath.compare(a, b)));
        assertEquals(diff.abs().intValue(), UMath.absDiff(a, b));
        assertEquals(sum.shiftRight(1).intValue(), UMath.midpoint(a, b));

        if (b != 0) {
            BigInteger[] qr = ba.divideAndRemainder(bb);
            assertEquals(qr[1].signum() == 0, UMath.isMultipleOf(a, b));
            assertEquals(qr[0].intValue(), UMath.div(a, b));
            assertEquals(qr[1].intValue(), UMath.rem(a, b));
            BigInteger ceil = qr[1].signum() == 0 ? qr[0] : qr[0].add(BigInteger.ONE);
            assertEquals(ceil.intValue(), UMath.ceilDiv(a, b));
        }
    }

    @Test
    void u64BoundaryMatrixAndRandomOracle() {
        for (long a : U64_BOUNDARIES) {
            for (long b : U64_BOUNDARIES) {
                verifyU64Pair(a, b);
            }
        }
        Random rng = new Random(0x5EED_0064L);
        byte[] buf = new byte[24];
        for (int i = 0; i < 100_000; i++) {
            long a = rng.nextLong();
            long b = rng.nextLong();
            verifyU64Pair(a, b);
            int len = UMath.writeDecAscii(buf, 2, a);
            String formatted = new String(buf, 2, len, StandardCharsets.US_ASCII);
            assertEquals(toBig(a).toString(), formatted);
            assertEquals(len, UMath.decimalLength(a));
            assertEquals(a, UMath.parseU64(formatted));
        }
    }

    private static void verifyU64Pair(long a, long b) {
        BigInteger ba = toBig(a);
        BigInteger bb = toBig(b);
        BigInteger sum = ba.add(bb);
        BigInteger diff = ba.subtract(bb);
        BigInteger prod = ba.multiply(bb);

        BigInteger shifted = ba.add(BigInteger.valueOf(b));
        assertEquals(
                U64.fromBits(shifted.max(BigInteger.ZERO).min(MAX_U64).longValue()),
                U64.fromBits(a).offsetSaturated(b));
        assertEquals(
                shifted.signum() < 0 || shifted.bitLength() > 64
                        ? Optional.empty()
                        : Optional.of(U64.fromBits(shifted.longValue())),
                U64.fromBits(a).tryOffset(b));
        assertEquals(
                diff.bitLength() < 64 ? OptionalLong.of(diff.longValue()) : OptionalLong.empty(),
                U64.fromBits(a).trySignedDiff(U64.fromBits(b)));

        assertEquals(sum.longValue(), UMath.add(a, b));
        assertEquals(diff.longValue(), UMath.sub(a, b));
        assertEquals(prod.longValue(), UMath.mul(a, b));

        assertEquals(sum.min(MAX_U64).longValue(), UMath.addSaturated(a, b));
        assertEquals(diff.max(BigInteger.ZERO).longValue(), UMath.subSaturated(a, b));
        assertEquals(prod.min(MAX_U64).longValue(), UMath.mulSaturated(a, b));

        assertEquals(sum.compareTo(MAX_U64) > 0, UMath.addOverflows(a, b));
        assertEquals(diff.signum() < 0, UMath.subUnderflows(a, b));
        assertEquals(prod.compareTo(MAX_U64) > 0, UMath.mulOverflows(a, b));
        assertEquals(prod.shiftRight(64).longValue(), UMath.mulHigh(a, b));
        assertEquals(fromBigU128(prod), UMath.mulFull(a, b));

        assertEquals(ba.compareTo(bb), Integer.signum(UMath.compare(a, b)));
        assertEquals(diff.abs().longValue(), UMath.absDiff(a, b));
        assertEquals(sum.shiftRight(1).longValue(), UMath.midpoint(a, b));

        if (b != 0L) {
            BigInteger[] qr = ba.divideAndRemainder(bb);
            assertEquals(qr[1].signum() == 0, UMath.isMultipleOf(a, b));
            assertEquals(qr[0].longValue(), UMath.div(a, b));
            assertEquals(qr[1].longValue(), UMath.rem(a, b));
            BigInteger ceil = qr[1].signum() == 0 ? qr[0] : qr[0].add(BigInteger.ONE);
            assertEquals(ceil.longValue(), UMath.ceilDiv(a, b));
        }
    }

    @Test
    void u128BoundaryMatrixAndRandomOracle() {
        for (U128 a : U128_BOUNDARIES) {
            verifyU128Decimal(toBig(a));
            for (U128 b : U128_BOUNDARIES) {
                verifyU128Pair(a, b);
            }
        }

        Random rng = new Random(0x5EED_0128L);
        byte[] buf = new byte[48];
        for (int i = 0; i < 100_000; i++) {
            U128 a = U128.fromBits(rng.nextLong(), rng.nextLong());
            U128 b = randomDivisor(a, rng, i);
            verifyU128Pair(a, b);

            if (i < 20_000) {
                BigInteger ba = toBig(a);
                String dec = a.toString();
                assertEquals(ba.toString(), dec);
                assertEquals(a, U128.parse(dec));
                int written = a.writeDecAscii(buf, 4);
                assertEquals(dec, new String(buf, 4, written, StandardCharsets.US_ASCII));
                int radix = 2 + rng.nextInt(35);
                String rs = a.toString(radix);
                assertEquals(ba.toString(radix), rs);
                assertEquals(a, U128.parse(rs, radix));
            }
        }
    }

    // Uniform random divisors rarely exercise one-limb division or large normalization shifts.
    private static U128 randomDivisor(U128 dividend, Random rng, int index) {
        switch (index & 7) {
            case 0:
                return U128.fromBits(0L, rng.nextLong() | 1L);
            case 1:
                return U128.fromBits(1L << rng.nextInt(64), rng.nextLong());
            case 2:
                return U128.fromBits(rng.nextLong() | Long.MIN_VALUE, rng.nextLong());
            case 3:
                long high = dividend.highBits() >>> (1 + rng.nextInt(4));
                return U128.fromBits(high, rng.nextLong() | 1L);
            default:
                return U128.fromBits(rng.nextLong(), rng.nextLong());
        }
    }

    private static void verifyU128Pair(U128 a, U128 b) {
        BigInteger ba = toBig(a);
        BigInteger bb = toBig(b);
        BigInteger sum = ba.add(bb);
        BigInteger diff = ba.subtract(bb);
        BigInteger prod = ba.multiply(bb);

        long delta = b.lowBits();
        BigInteger shifted = ba.add(BigInteger.valueOf(delta));
        assertEquals(fromBigU128(shifted.max(BigInteger.ZERO).min(MAX_U128)), a.offsetSaturated(delta));
        if (shifted.signum() < 0 || shifted.bitLength() > 128) {
            assertFalse(a.tryOffset(delta).isPresent());
        } else {
            U128 result = a.tryOffset(delta).get();
            assertEquals(fromBigU128(shifted), result);
            // Two independent random U128 values almost never have a difference that fits in a long.
            assertEquals(delta, result.trySignedDiff(a).getAsLong());
        }
        assertEquals(
                diff.bitLength() < 64 ? OptionalLong.of(diff.longValue()) : OptionalLong.empty(), a.trySignedDiff(b));

        assertEquals(fromBigU128(sum), a.add(b));
        assertEquals(fromBigU128(diff), a.sub(b));
        assertEquals(fromBigU128(prod), a.mul(b));

        assertEquals(fromBigU128(sum.min(MAX_U128)), a.addSaturated(b));
        assertEquals(fromBigU128(diff.max(BigInteger.ZERO)), a.subSaturated(b));
        assertEquals(fromBigU128(prod.min(MAX_U128)), a.mulSaturated(b));

        if (sum.compareTo(MAX_U128) > 0) {
            assertFalse(a.tryAdd(b).isPresent());
        } else {
            assertEquals(fromBigU128(sum), a.addExact(b));
            assertEquals(fromBigU128(sum), a.tryAdd(b).get());
        }
        if (diff.signum() < 0) {
            assertFalse(a.trySub(b).isPresent());
        } else {
            assertEquals(fromBigU128(diff), a.subExact(b));
            assertEquals(fromBigU128(diff), a.trySub(b).get());
        }
        if (prod.compareTo(MAX_U128) > 0) {
            assertFalse(a.tryMul(b).isPresent());
        } else {
            assertEquals(fromBigU128(prod), a.mulExact(b));
            assertEquals(fromBigU128(prod), a.tryMul(b).get());
        }

        assertEquals(ba.compareTo(bb), Integer.signum(a.compareTo(b)));
        assertEquals(fromBigU128(diff.abs()), a.absDiff(b));
        assertEquals(fromBigU128(sum.shiftRight(1)), a.midpoint(b));

        if (!b.isZero()) {
            BigInteger[] qr = ba.divideAndRemainder(bb);
            assertEquals(qr[1].signum() == 0, a.isMultipleOf(b));
            assertEquals(fromBigU128(qr[0]), a.div(b));
            assertEquals(fromBigU128(qr[1]), a.rem(b));
            BigInteger ceil = qr[1].signum() == 0 ? qr[0] : qr[0].add(BigInteger.ONE);
            assertEquals(fromBigU128(ceil), a.ceilDiv(b));
            if (b.highBits() == 0L) {
                assertEquals(fromBigU128(qr[0]), a.div(b.low()));
                assertEquals(qr[1].longValue(), a.rem(b.low()).bits());
            }
        } else {
            assertThrows(ArithmeticException.class, () -> a.div(b));
            assertThrows(ArithmeticException.class, () -> a.rem(b));
            assertThrows(ArithmeticException.class, () -> a.ceilDiv(b));
        }
    }

    @Test
    void u128ShiftRotateAndBitOpsOracle() {
        Random rng = new Random(0xB175_0128L);
        for (int i = 0; i < 20_000; i++) {
            U128 a = U128.fromBits(rng.nextLong(), rng.nextLong());
            BigInteger ba = toBig(a);
            int s = rng.nextInt(140) - 5;
            int sm = s & 127;
            assertEquals(fromBigU128(ba.shiftLeft(sm)), a.shl(s));
            assertEquals(fromBigU128(ba.shiftRight(sm)), a.shr(s));
            assertEquals(
                    s >= 0 && s < 128, a.tryShl(s).isPresent() && a.tryShr(s).isPresent());
            assertEquals(fromBigU128(ba.shiftLeft(sm).or(ba.shiftRight(128 - sm))), a.rotateLeft(s));
            assertEquals(fromBigU128(ba.shiftRight(sm).or(ba.shiftLeft(128 - sm))), a.rotateRight(s));
            assertEquals(ba.bitCount(), a.bitCount());
        }
    }

    @Test
    void u128DecimalWritesCheckTheWholeDestination() {
        // One limb, two decimal groups, and three decimal groups.
        for (U128 value : new U128[] {U64.MAX.toU128(), U128.fromBits(1L, 0L), U128.MAX}) {
            String digits = toBig(value).toString();
            byte[] dst = new byte[digits.length() + 1];
            dst[0] = '!';
            assertEquals(digits.length(), value.writeDecAscii(dst, 1));
            assertEquals("!" + digits, new String(dst, StandardCharsets.US_ASCII));
            byte[] original = dst.clone();
            assertThrows(IndexOutOfBoundsException.class, () -> value.writeDecAscii(dst, 2));
            assertArrayEquals(original, dst);
        }
    }

    @Test
    void u128PowerOfTwoRadicesAcrossBitLengths() {
        for (int radix : new int[] {2, 4, 8, 16, 32}) {
            assertEquals("0", U128.ZERO.toString(radix));
            for (int bits = 1; bits <= U128.BITS; bits++) {
                BigInteger first = BigInteger.ONE.shiftLeft(bits - 1);
                BigInteger last = first.shiftLeft(1).subtract(BigInteger.ONE);
                assertEquals(first.toString(radix), fromBigU128(first).toString(radix));
                assertEquals(last.toString(radix), fromBigU128(last).toString(radix));
            }
        }
    }

    @Test
    void u128BinaryExpandsEveryBytePattern() {
        for (int b = 0; b < 256; b++) {
            U128 value = U128.fromBits(0x100L | b, ((long) b << 56) | (b ^ 0xFF));
            assertEquals(toBig(value).toString(2), value.toString(2));
        }
    }

    @Test
    void u128HexAcrossLimbAndWriterBoundaries() {
        String full = "FEDCBA9876543210800000000000000F";
        for (int digits = 1; digits <= full.length(); digits++) {
            String hex = full.substring(0, digits);
            BigInteger expected = new BigInteger(hex, 16);
            U128 value = fromBigU128(expected);
            assertEquals(expected.toString(16), value.toString(16));
            assertEquals(String.format(Locale.ROOT, "%032x", expected), value.toFixedHex());

            String slice = "x+" + hex + "!";
            assertEquals(value, U128.parse(slice, 1, slice.length() - 1, 16));
            assertEquals(value, U128.parse(CharBuffer.wrap(slice), 1, slice.length() - 1, 16));
        }
        assertEquals(U128.fromBits(10L, -1L), U128.parse("\uFF21FFFFFFFFFFFFFFFF", 16));
        assertEquals(U128.parse(full, 16), U128.parse("\u0660" + full, 16));
        assertThrows(NumberFormatException.class, () -> U128.parse("gFFFFFFFFFFFFFFFF", 16));
        assertThrows(NumberFormatException.class, () -> U128.parse(CharBuffer.wrap("FFFFFFFFFFFFFFFFg"), 16));
        assertThrows(NumberFormatException.class, () -> U128.parse(CharBuffer.wrap("1" + full), 16));
    }

    @Test
    void radixRoundTripsAndOverflow() {
        U128[] values = {
            U128.ZERO,
            U128.ONE,
            U64.MAX.toU128(),
            U128.fromBits(1L, 0L),
            U128.fromBits(0x8AC7_2304_89E8_0000L, 123456789L),
            U128.MAX
        };
        for (int radix = Character.MIN_RADIX; radix <= Character.MAX_RADIX; radix++) {
            String maxU8 = MAX_U8.toString(radix);
            String maxU16 = MAX_U16.toString(radix);
            String maxU32 = MAX_U32.toString(radix);
            String maxU64 = MAX_U64.toString(radix);
            String maxU128 = MAX_U128.toString(radix);

            assertEquals((byte) 0xFF, UMath.parseU8("xx" + maxU8 + "yy", 2, 2 + maxU8.length(), radix));
            assertEquals((short) 0xFFFF, UMath.parseU16("xx" + maxU16 + "yy", 2, 2 + maxU16.length(), radix));
            assertEquals(-1, UMath.parseU32("xx" + maxU32 + "yy", 2, 2 + maxU32.length(), radix));
            assertEquals(-1L, UMath.parseU64("xx" + maxU64 + "yy", 2, 2 + maxU64.length(), radix));
            assertEquals(U128.MAX, U128.parse("xx" + maxU128 + "yy", 2, 2 + maxU128.length(), radix));
            assertEquals(U128.MAX, U128.parse("+" + maxU128, radix));
            assertEquals(U128.MAX, U128.parse("+0000000000000000000000" + maxU128, radix));

            for (U128 value : values) {
                String digits = toBig(value).toString(radix);
                assertEquals(digits, value.toString(radix));
                assertEquals(value, U128.parse(digits, radix));
            }
            String overU128 = MOD_U128.toString(radix);
            int r = radix;
            assertThrows(NumberFormatException.class, () -> UMath.parseU32(MOD_U32.toString(r), r));
            assertThrows(NumberFormatException.class, () -> UMath.parseU64(MOD_U64.toString(r), r));
            assertThrows(NumberFormatException.class, () -> U128.parse(overU128, r));
            assertThrows(NumberFormatException.class, () -> U128.parse(maxU128 + "0", r));
            assertThrows(NumberFormatException.class, () -> U128.parse("1+" + maxU128, r));
        }
    }

    @Test
    void primitiveParsingAcrossDigitLengths() {
        for (int radix = Character.MIN_RADIX; radix <= Character.MAX_RADIX; radix++) {
            BigInteger base = BigInteger.valueOf(radix);
            for (BigInteger power = base; power.compareTo(MOD_U64) <= 0; power = power.multiply(base)) {
                BigInteger expected = power.subtract(BigInteger.ONE);
                String slice = "!+" + expected.toString(radix) + "!";
                int end = slice.length() - 1;
                for (CharSequence input : new CharSequence[] {slice, CharBuffer.wrap(slice)}) {
                    if (expected.bitLength() <= Integer.SIZE) {
                        assertEquals(expected.intValue(), UMath.parseU32(input, 1, end, radix));
                    }
                    assertEquals(expected.longValue(), UMath.parseU64(input, 1, end, radix));
                }
            }
            verifyPaddedParsing(radix);
        }
    }

    private static void verifyPaddedParsing(int radix) {
        // Non-ASCII zeros can extend the input beyond the maximum unpadded digit count.
        String prefix = "+000\u0660\uFF10";
        assertEquals(-1, UMath.parseU32(CharBuffer.wrap(prefix + MAX_U32.toString(radix)), radix));
        assertEquals(-1L, UMath.parseU64(CharBuffer.wrap(prefix + MAX_U64.toString(radix)), radix));
        assertThrows(NumberFormatException.class, () -> UMath.parseU32(prefix + MOD_U32.toString(radix), radix));
        assertThrows(NumberFormatException.class, () -> UMath.parseU64(prefix + MOD_U64.toString(radix), radix));
        assertThrows(NumberFormatException.class, () -> UMath.parseU32("1!", radix));
        assertThrows(NumberFormatException.class, () -> UMath.parseU64(CharBuffer.wrap("!1"), radix));
    }

    @Test
    void u128DecimalOverflowAndUnicodePadding() {
        BigInteger base = BigInteger.TEN.pow(19);
        // A prefix of 2^64 still fits after another 19 digits. A prefix of 2^65 never does.
        String tooLarge = MOD_U64.shiftLeft(1).multiply(base).toString();
        for (String digits : new String[] {MOD_U128.toString(), tooLarge, MAX_U128 + "0"}) {
            assertThrows(NumberFormatException.class, () -> U128.parse(digits));
            assertThrows(NumberFormatException.class, () -> U128.parse(CharBuffer.wrap("+" + digits)));
        }

        String padded = "+\u06600000000000000000000\u0660" + MAX_U128;
        assertEquals(U128.MAX, U128.parse(padded));
        assertEquals(U128.MAX, U128.parse(CharBuffer.wrap(padded)));
        assertThrows(NumberFormatException.class, () -> U128.parse("1" + base + "x"));
    }

    @Test
    void u128DecimalPowerBoundaries() {
        for (BigInteger base : new BigInteger[] {BigInteger.valueOf(2), BigInteger.TEN}) {
            for (BigInteger power = BigInteger.ONE; power.bitLength() <= U128.BITS; power = power.multiply(base)) {
                verifyDecimalNeighbors(power);
            }
        }
        verifyDecimalNeighbors(BigInteger.TEN.pow(19).shiftLeft(64));
        BigInteger e38 = BigInteger.TEN.pow(38);
        verifyDecimalNeighbors(e38.multiply(BigInteger.valueOf(2)));
        verifyDecimalNeighbors(e38.multiply(BigInteger.valueOf(3)));
    }

    private static void verifyDecimalNeighbors(BigInteger n) {
        verifyU128Decimal(n.subtract(BigInteger.ONE));
        verifyU128Decimal(n);
        verifyU128Decimal(n.add(BigInteger.ONE));
    }

    private static void verifyU128Decimal(BigInteger expected) {
        U128 value = fromBigU128(expected);
        String digits = expected.toString();
        assertEquals(value, U128.parse(digits));
        String slice = "x+" + digits + "!";
        assertEquals(value, U128.parse(CharBuffer.wrap(slice), 1, slice.length() - 1, 10));
        assertEquals(digits.length(), value.decimalLength());
        assertEquals(digits, value.toString());
        byte[] dst = new byte[digits.length() + 2];
        dst[0] = '[';
        dst[dst.length - 1] = ']';
        assertEquals(digits.length(), value.writeDecAscii(dst, 1));
        assertEquals("[" + digits + "]", new String(dst, StandardCharsets.US_ASCII));
    }
}
