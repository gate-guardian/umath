// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.bench;

import dev.gateguardian.umath.U64;
import dev.gateguardian.umath.U8;
import dev.gateguardian.umath.UMath;
import dev.gateguardian.umath.Unsigned;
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
public class UMathBenchmark {
    private static final int BATCH_SIZE = 64;
    private static final int INDEX_MASK = BATCH_SIZE - 1;

    @State(Scope.Thread)
    public static class Operands {
        private @Unsigned long left;
        private @Unsigned long right;
        private @Unsigned byte leftByte;
        private @Unsigned byte rightByte;
        private @Unsigned long smallValue;

        @Setup
        public void setup() {
            left = 0xFEDC_BA98_7654_3210L;
            right = 0x9E37_79B9_7F4A_7C15L;
            leftByte = (byte) 200;
            rightByte = (byte) 100;
            smallValue = 42L;
        }
    }

    @State(Scope.Thread)
    public static class Buffers {
        private final byte[] ioBuffer = new byte[16];
        private final byte[] asciiBuffer = new byte[32];
        private String u64Slice;
        private String u32Slice;

        @Setup
        public void setup(Operands inputs) {
            UMath.writeU64LE(ioBuffer, 1, inputs.left);
            u64Slice = "prefix:18446744073709551615:suffix";
            u32Slice = "prefix:4294967295:suffix";
        }
    }

    @State(Scope.Thread)
    public static class Samples {
        private final @Unsigned int[] ints = new int[BATCH_SIZE];
        private final @Unsigned long[] longs = new long[BATCH_SIZE];
        private final U64[] u64Values = new U64[BATCH_SIZE];
        private final String[] u64Decimals = new String[BATCH_SIZE];
        private final String[] u64Binary = new String[BATCH_SIZE];
        private final String[] u64Hex = new String[BATCH_SIZE];
        private int index;

        @Setup
        public void setup() {
            Random rng = new Random(0x5EED_64L);
            for (int i = 0; i < BATCH_SIZE; i++) {
                ints[i] = rng.nextInt() >>> (i & 31);
                @Unsigned long bits = rng.nextLong();
                u64Binary[i] = Long.toBinaryString(bits);
                u64Hex[i] = Long.toHexString(bits);
                longs[i] = bits >>> (i & 63);
                u64Values[i] = U64.fromBits(longs[i] | 0x100L);
                u64Decimals[i] = UMath.toUnsignedString(longs[i]);
            }
        }

        private int nextIndex() {
            return index++ & INDEX_MASK;
        }
    }

    // Arithmetic and bit operations

    @Benchmark
    public @Unsigned long addU64(Operands inputs) {
        return UMath.add(inputs.left, inputs.right);
    }

    @Benchmark
    public @Unsigned long addSaturatedU64(Operands inputs) {
        return UMath.addSaturated(inputs.left, inputs.right);
    }

    @Benchmark
    public @Unsigned long mulHighU64(Operands inputs) {
        return UMath.mulHigh(inputs.left, inputs.right);
    }

    @Benchmark
    public @Unsigned int mulSaturatedU32(Samples samples) {
        int i = samples.nextIndex();
        return UMath.mulSaturated(samples.ints[i], samples.ints[(i + 1) & INDEX_MASK]);
    }

    @Benchmark
    public U8 u8AddSaturated(Operands inputs) {
        return U8.fromBits(inputs.leftByte).addSaturated(U8.fromBits(inputs.rightByte));
    }

    @Benchmark
    public int trailingZerosU8(Samples samples) {
        return UMath.trailingZeros((byte) samples.ints[samples.nextIndex()]);
    }

    // Binary I/O, text output and parsing

    @Benchmark
    public @Unsigned long readU64LE(Buffers buffers) {
        return UMath.readU64LE(buffers.ioBuffer, 1);
    }

    @Benchmark
    public void writeU64LE(Operands inputs, Buffers buffers) {
        UMath.writeU64LE(buffers.ioBuffer, 1, inputs.left);
    }

    @Benchmark
    public String toFixedHexU64(Operands inputs) {
        return UMath.toFixedHex(inputs.left);
    }

    @Benchmark
    public int writeHexAsciiU64(Operands inputs, Buffers buffers) {
        return UMath.writeHexAscii(buffers.asciiBuffer, 0, inputs.left);
    }

    @Benchmark
    public int writeDecAsciiU64(Operands inputs, Buffers buffers) {
        return UMath.writeDecAscii(buffers.asciiBuffer, 0, inputs.left);
    }

    @Benchmark
    public @Unsigned int parseU32Slice(Buffers buffers) {
        return UMath.parseU32(buffers.u32Slice, 7, 17, 10);
    }

    @Benchmark
    public @Unsigned long parseU64Slice(Buffers buffers) {
        return UMath.parseU64(buffers.u64Slice, 7, 27, 10);
    }

    @Benchmark
    public @Unsigned long parseU64Binary(Samples samples) {
        return UMath.parseU64(samples.u64Binary[samples.nextIndex()], 2);
    }

    @Benchmark
    public @Unsigned long parseU64Hex(Samples samples) {
        return UMath.parseU64(samples.u64Hex[samples.nextIndex()], 16);
    }

    // Each invocation processes the entire batch.

    @Benchmark
    public int decimalLengthU32(Samples samples) {
        int acc = 0;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc += UMath.decimalLength(samples.ints[i]);
        }
        return acc;
    }

    @Benchmark
    public int decimalLengthU64(Samples samples) {
        int acc = 0;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc += UMath.decimalLength(samples.longs[i]);
        }
        return acc;
    }

    @Benchmark
    public long parseU64DecimalBatch(Samples samples) {
        long acc = 0L;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc ^= UMath.parseU64(samples.u64Decimals[i]);
        }
        return acc;
    }

    // Loop-carried values and escaping results

    @Benchmark
    public @Unsigned long u64ChainNoEscape(Operands inputs, Samples samples) {
        U64 acc = U64.fromBits(inputs.left);
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc = acc.mul(samples.u64Values[i]).add(samples.u64Values[(i + 1) & INDEX_MASK]);
        }
        return acc.bits();
    }

    @Benchmark
    public @Unsigned long u64ChainPrimitive(Operands inputs, Samples samples) {
        @Unsigned long acc = inputs.left;
        for (int i = 0; i < BATCH_SIZE; i++) {
            acc = UMath.add(
                    UMath.mul(acc, samples.u64Values[i].bits()), samples.u64Values[(i + 1) & INDEX_MASK].bits());
        }
        return acc;
    }

    @Benchmark
    public U64 u64EscapeSmall(Operands inputs) {
        return U64.fromBits(inputs.smallValue);
    }
}
