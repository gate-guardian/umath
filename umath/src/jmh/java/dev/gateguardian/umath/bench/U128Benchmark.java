// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.bench;

import dev.gateguardian.umath.U128;
import dev.gateguardian.umath.U64;
import java.math.BigInteger;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Thread)
public class U128Benchmark {
    private static final BigInteger MASK_128 = BigInteger.ONE.shiftLeft(128).subtract(BigInteger.ONE);

    private U128 value;
    private U128 operand;
    private U64 divisor64;
    private BigInteger bigValue;
    private BigInteger bigOperand;
    private BigInteger bigDivisor64;
    private String decimal;
    private byte[] asciiBuffer;
    private byte[] exactBuffer;
    private U128[] values;
    private U128[] operands;
    private U64[] divisors64;
    private String[] decimals;
    private String[] hexStrings;
    private int index;
    private long smallValue;

    @Setup
    public void setup() {
        value = U128.fromBits(0x1234_5678_9ABC_DEF0L, 0xFEDC_BA98_7654_3211L);
        operand = U128.fromBits(0x0000_0000_0123_4567L, 0x89AB_CDEF_0123_4567L);
        divisor64 = U64.parse("10000000000000000000");
        bigValue = new BigInteger(value.toFixedHex(), 16);
        bigOperand = new BigInteger(operand.toFixedHex(), 16);
        bigDivisor64 = new BigInteger(divisor64.toFixedHex(), 16);
        decimal = value.toString();
        asciiBuffer = new byte[48];
        exactBuffer = new byte[decimal.length()];

        Random rng = new Random(0x5EED_128L);
        values = new U128[64];
        operands = new U128[64];
        divisors64 = new U64[64];
        decimals = new String[64];
        hexStrings = new String[64];
        for (int i = 0; i < 64; i++) {
            int bits = 1 + ((i * 2) % 128);
            BigInteger v = new BigInteger(bits, rng);
            BigInteger o = new BigInteger(Math.max(1, bits - (i % 17)), rng).max(BigInteger.ONE);
            long d = rng.nextLong() | 1L;
            if ((i & 1) == 0) {
                d = (d & 0x7FFF_FFFF_FFFF_FFFFL) | 1L;
            }
            values[i] = U128.parse(v.toString());
            operands[i] = U128.parse(o.toString());
            divisors64[i] = U64.fromBits(d);
            decimals[i] = values[i].toString();
            hexStrings[i] = values[i].toFixedHex();
        }
        smallValue = 1L;
    }

    @Benchmark
    public U128 u128Mul() {
        return value.mul(operand);
    }

    @Benchmark
    public BigInteger bigIntMul() {
        return bigValue.multiply(bigOperand).and(MASK_128);
    }

    @Benchmark
    public U128 u128Div64() {
        return value.div(divisor64);
    }

    @Benchmark
    public BigInteger bigIntDiv64() {
        return bigValue.divide(bigDivisor64);
    }

    @Benchmark
    public U128 u128Div128() {
        return value.div(operand);
    }

    @Benchmark
    public BigInteger bigIntDiv128() {
        return bigValue.divide(bigOperand);
    }

    @Benchmark
    public String u128ToDecimal() {
        return value.toString();
    }

    @Benchmark
    public int u128WriteDecAscii() {
        return value.writeDecAscii(asciiBuffer, 0);
    }

    @Benchmark
    public int u128DecimalLength() {
        return value.decimalLength();
    }

    @Benchmark
    public int u128WriteDecAsciiExact() {
        return value.writeDecAscii(exactBuffer, 0);
    }

    @Benchmark
    public int u128WriteHexAscii() {
        return value.writeHexAscii(asciiBuffer, 0);
    }

    @Benchmark
    public U128 u128ParseDecimal() {
        return U128.parse(decimal);
    }

    @Benchmark
    public String bigIntToDecimal() {
        return bigValue.toString();
    }

    @Benchmark
    public U128 u128Sqrt() {
        int i = index++ & 63;
        return values[i].sqrt();
    }

    @Benchmark
    public U128 u128MulSaturated() {
        int i = index++ & 63;
        return values[i].mulSaturated(operands[i]);
    }

    @Benchmark
    public U128 u128MulExact() {
        int i = index++ & 63;
        U128 a = values[i];
        U128 b = a.highBits() != 0L ? operand.shr(64) : operands[i];
        return a.mulExact(b.isZero() ? U128.ONE : b);
    }

    @Benchmark
    public String u128ToRadix36() {
        int i = index++ & 63;
        return values[i].toString(36);
    }

    @Benchmark
    public U128 u128ParseRadix16() {
        int i = index++ & 63;
        return U128.parse(hexStrings[i], 16);
    }

    @Benchmark
    public long u128Div64Batch() {
        long acc = 0L;
        for (int i = 0; i < 64; i++) {
            acc ^= values[i].div(divisors64[i]).lowBits();
        }
        return acc;
    }

    @Benchmark
    public long u128Div128Batch() {
        long acc = 0L;
        for (int i = 0; i < 64; i++) {
            acc ^= values[i].div(operands[i]).lowBits();
        }
        return acc;
    }

    @Benchmark
    public int u128DecimalLengthBatch() {
        int acc = 0;
        for (int i = 0; i < 64; i++) {
            acc += values[i].decimalLength();
        }
        return acc;
    }

    @Benchmark
    public int u128WriteDecAsciiBatch() {
        int acc = 0;
        for (int i = 0; i < 64; i++) {
            acc += values[i].writeDecAscii(asciiBuffer, 0);
        }
        return acc;
    }

    @Benchmark
    public long u128ParseDecimalBatch() {
        long acc = 0L;
        for (int i = 0; i < 64; i++) {
            acc ^= U128.parse(decimals[i]).lowBits();
        }
        return acc;
    }

    @Benchmark
    public long u128ChainNoEscape() {
        U128 acc = value;
        for (int i = 0; i < 64; i++) {
            acc = acc.mul(operands[i]).add(values[i]);
        }
        return acc.lowBits();
    }

    @Benchmark
    public U128 u128EscapeSmall() {
        return U128.fromBits(0L, smallValue);
    }

    @Benchmark
    public U128 u128EscapeLarge() {
        int i = index++ & 63;
        return U128.fromBits(values[i].highBits() | 1L, values[i].lowBits());
    }
}
