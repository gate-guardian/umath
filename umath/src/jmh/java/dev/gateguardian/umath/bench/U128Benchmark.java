// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.bench;

import dev.gateguardian.umath.U128;
import dev.gateguardian.umath.U64;
import dev.gateguardian.umath.Unsigned;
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
public class U128Benchmark {
    private static final int BATCH_SIZE = 64;
    private static final int INDEX_MASK = BATCH_SIZE - 1;
    private static final BigInteger MASK_128 = BigInteger.ONE.shiftLeft(128).subtract(BigInteger.ONE);

    @State(Scope.Thread)
    public static class Operands {
        private U128 value;
        private U128 operand;
        private U64 divisor64;
        private @Unsigned long smallValue;

        @Setup
        public void setup() {
            value = U128.fromBits(0x1234_5678_9ABC_DEF0L, 0xFEDC_BA98_7654_3211L);
            operand = U128.fromBits(0x0000_0000_0123_4567L, 0x89AB_CDEF_0123_4567L);
            divisor64 = U64.parse("10000000000000000000");
            smallValue = 1L;
        }
    }

    @State(Scope.Thread)
    public static class BigOperands {
        private BigInteger value;
        private BigInteger operand;
        private BigInteger divisor64;

        @Setup
        public void setup(Operands inputs) {
            value = new BigInteger(inputs.value.toFixedHex(), 16);
            operand = new BigInteger(inputs.operand.toFixedHex(), 16);
            divisor64 = new BigInteger(inputs.divisor64.toFixedHex(), 16);
        }
    }

    @State(Scope.Thread)
    public static class Samples {
        private final U128[] values = new U128[BATCH_SIZE];
        private final U128[] operands = new U128[BATCH_SIZE];
        private final U128[] exactOperands = new U128[BATCH_SIZE];
        private final U64[] divisors64 = new U64[BATCH_SIZE];
        private int index;

        @Setup
        public void setup() {
            Random rng = new Random(0x5EED_128L);
            for (int i = 0; i < BATCH_SIZE; i++) {
                int bits = 1 + i * U128.BITS / BATCH_SIZE;
                BigInteger v = new BigInteger(bits, rng);
                BigInteger o = new BigInteger(Math.max(1, bits - (i % 17)), rng).max(BigInteger.ONE);
                long d = rng.nextLong() | 1L;
                if ((i & 1) == 0) {
                    d &= Long.MAX_VALUE;
                }
                values[i] = U128.parse(v.toString());
                operands[i] = U128.parse(o.toString());
                divisors64[i] = U64.fromBits(d);
                // Keep mulExact on the successful path without timing operand selection.
                int excess = Math.max(0, v.bitLength() + o.bitLength() - U128.BITS);
                exactOperands[i] = operands[i].shr(excess);
            }
        }

        private int nextIndex() {
            return index++ & INDEX_MASK;
        }

        private U128 nextValue() {
            return values[nextIndex()];
        }
    }

    @State(Scope.Thread)
    public static class Text {
        private String decimal;
        private String maxDecimal;
        private String hex;
        private final byte[] asciiBuffer = new byte[48];
        private byte[] exactBuffer;

        @Setup
        public void setup(Operands inputs) {
            decimal = inputs.value.toString();
            maxDecimal = U128.MAX.toString();
            hex = inputs.value.toFixedHex();
            exactBuffer = new byte[decimal.length()];
        }
    }

    @State(Scope.Thread)
    public static class TextSamples {
        private final String[] decimals = new String[BATCH_SIZE];
        private final String[] hexStrings = new String[BATCH_SIZE];
        private int index;

        @Setup
        public void setup(Samples samples) {
            for (int i = 0; i < BATCH_SIZE; i++) {
                decimals[i] = samples.values[i].toString();
                hexStrings[i] = samples.values[i].toFixedHex();
            }
        }

        private String nextHex() {
            return hexStrings[index++ & INDEX_MASK];
        }
    }

    // Arithmetic and matching BigInteger baselines

    @Benchmark
    public U128 u128Mul(Operands inputs) {
        return inputs.value.mul(inputs.operand);
    }

    @Benchmark
    public BigInteger bigIntMul(BigOperands big) {
        return big.value.multiply(big.operand).and(MASK_128);
    }

    @Benchmark
    public U128 u128Div64(Operands inputs) {
        return inputs.value.div(inputs.divisor64);
    }

    @Benchmark
    public BigInteger bigIntDiv64(BigOperands big) {
        return big.value.divide(big.divisor64);
    }

    @Benchmark
    public U128 u128Div128(Operands inputs) {
        return inputs.value.div(inputs.operand);
    }

    @Benchmark
    public BigInteger bigIntDiv128(BigOperands big) {
        return big.value.divide(big.operand);
    }

    @Benchmark
    public U128 u128MulSaturated(Samples samples) {
        int i = samples.nextIndex();
        return samples.values[i].mulSaturated(samples.operands[i]);
    }

    @Benchmark
    public U128 u128MulExact(Samples samples) {
        int i = samples.nextIndex();
        return samples.values[i].mulExact(samples.exactOperands[i]);
    }

    @Benchmark
    public U128 u128Sqrt(Samples samples) {
        return samples.nextValue().sqrt();
    }

    // Formatting and parsing

    @Benchmark
    public String u128ToDecimal(Operands inputs) {
        return inputs.value.toString();
    }

    @Benchmark
    public String bigIntToDecimal(BigOperands big) {
        return big.value.toString();
    }

    @Benchmark
    public int u128DecimalLength(Operands inputs) {
        return inputs.value.decimalLength();
    }

    @Benchmark
    public int u128WriteDecAscii(Operands inputs, Text text) {
        return inputs.value.writeDecAscii(text.asciiBuffer, 0);
    }

    @Benchmark
    public int u128WriteDecAsciiExact(Operands inputs, Text text) {
        return inputs.value.writeDecAscii(text.exactBuffer, 0);
    }

    @Benchmark
    public U128 u128ParseDecimal(Text text) {
        return U128.parse(text.decimal);
    }

    @Benchmark
    public U128 u128ParseDecimalMax(Text text) {
        return U128.parse(text.maxDecimal);
    }

    @Benchmark
    public String u128ToRadix16(Samples samples) {
        return samples.nextValue().toString(16);
    }

    @Benchmark
    public String u128ToFixedHex(Operands inputs) {
        return inputs.value.toFixedHex();
    }

    @Benchmark
    public int u128WriteHexAscii(Operands inputs, Text text) {
        return inputs.value.writeHexAscii(text.asciiBuffer, 0);
    }

    @Benchmark
    public U128 u128ParseRadix16(TextSamples texts) {
        return U128.parse(texts.nextHex(), 16);
    }

    @Benchmark
    public U128 u128ParseRadix16Full(Text text) {
        return U128.parse(text.hex, 16);
    }

    @Benchmark
    public String u128ToRadix36(Samples samples) {
        return samples.nextValue().toString(36);
    }

    // Each invocation processes the entire batch.

    @Benchmark
    public long u128Div64Batch(Samples samples) {
        long acc = 0L;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc ^= samples.values[i].div(samples.divisors64[i]).lowBits();
        }
        return acc;
    }

    @Benchmark
    public long u128Div128Batch(Samples samples) {
        long acc = 0L;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc ^= samples.values[i].div(samples.operands[i]).lowBits();
        }
        return acc;
    }

    @Benchmark
    public int u128DecimalLengthBatch(Samples samples) {
        int acc = 0;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc += samples.values[i].decimalLength();
        }
        return acc;
    }

    @Benchmark
    public int u128WriteDecAsciiBatch(Samples samples, Text text) {
        int acc = 0;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc += samples.values[i].writeDecAscii(text.asciiBuffer, 0);
        }
        return acc;
    }

    @Benchmark
    public long u128ParseDecimalBatch(TextSamples texts) {
        long acc = 0L;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc ^= U128.parse(texts.decimals[i]).lowBits();
        }
        return acc;
    }

    @Benchmark
    public long u128ParseDecimalBatchBothLimbs(TextSamples texts) {
        long acc = 0L;
        for (String text : texts.decimals) {
            U128 parsed = U128.parse(text);
            acc ^= parsed.highBits() ^ parsed.lowBits();
        }
        return acc;
    }

    // Loop-carried values and escaping results

    @Benchmark
    public long u128ChainNoEscape(Operands inputs, Samples samples) {
        U128 acc = inputs.value;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc = acc.mul(samples.operands[i]).add(samples.values[i]);
        }
        return acc.highBits() ^ acc.lowBits();
    }

    @Benchmark
    public long u128ChainLimbs(Operands inputs, Samples samples) {
        @Unsigned long high = inputs.value.highBits();
        @Unsigned long low = inputs.value.lowBits();
        for (int i = 0; i < BATCH_SIZE; i++) {
            U128 next = U128.fromBits(high, low).mul(samples.operands[i]).add(samples.values[i]);
            high = next.highBits();
            low = next.lowBits();
        }
        return high ^ low;
    }

    @Benchmark
    public U128 u128EscapeSmall(Operands inputs) {
        return U128.fromBits(0L, inputs.smallValue);
    }

    @Benchmark
    public U128 u128EscapeLarge(Samples samples) {
        U128 sample = samples.nextValue();
        return U128.fromBits(sample.highBits() | 1L, sample.lowBits());
    }
}
