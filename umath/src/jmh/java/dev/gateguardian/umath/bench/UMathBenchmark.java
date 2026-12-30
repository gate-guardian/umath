// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.bench;

import dev.gateguardian.umath.U64;
import dev.gateguardian.umath.U8;
import dev.gateguardian.umath.UMath;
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
public class UMathBenchmark {
    private long left;
    private long right;
    private byte leftByte;
    private byte rightByte;
    private byte[] ioBuffer;
    private byte[] asciiBuffer;
    private String decimalField;
    private int[] ints;
    private long[] longs;
    private U64[] u64Values;
    private String[] u64Decimals;
    private String u32Slice;
    private int index;
    private long smallValue;

    @Setup
    public void setup() {
        left = 0xFEDC_BA98_7654_3210L;
        right = 0x9E37_79B9_7F4A_7C15L;
        leftByte = (byte) 200;
        rightByte = (byte) 100;
        ioBuffer = new byte[16];
        asciiBuffer = new byte[32];
        decimalField = "prefix:18446744073709551615:suffix";
        u32Slice = "prefix:4294967295:suffix";
        UMath.writeU64LE(ioBuffer, 1, left);

        Random rng = new Random(0x5EED_64L);
        ints = new int[64];
        longs = new long[64];
        u64Values = new U64[64];
        u64Decimals = new String[64];
        for (int i = 0; i < 64; i++) {
            int shift32 = i & 31;
            int shift64 = i & 63;
            ints[i] = rng.nextInt() >>> shift32;
            longs[i] = rng.nextLong() >>> shift64;
            u64Values[i] = U64.fromBits(longs[i] | 0x100L);
            u64Decimals[i] = UMath.toUnsignedString(longs[i]);
        }
        smallValue = 42L;
    }

    @Benchmark
    public long addU64() {
        return UMath.add(left, right);
    }

    @Benchmark
    public long addSaturatedU64() {
        return UMath.addSaturated(left, right);
    }

    @Benchmark
    public long mulHighU64() {
        return UMath.mulHigh(left, right);
    }

    @Benchmark
    public long readU64LE() {
        return UMath.readU64LE(ioBuffer, 1);
    }

    @Benchmark
    public void writeU64LE() {
        UMath.writeU64LE(ioBuffer, 1, left);
    }

    @Benchmark
    public long parseU64Slice() {
        return UMath.parseU64(decimalField, 7, 27, 10);
    }

    @Benchmark
    public int writeDecAsciiU64() {
        return UMath.writeDecAscii(asciiBuffer, 0, left);
    }

    @Benchmark
    public U8 u8AddSaturated() {
        return U8.fromBits(leftByte).addSaturated(U8.fromBits(rightByte));
    }

    @Benchmark
    public String toFixedHexU64() {
        return UMath.toFixedHex(left);
    }

    @Benchmark
    public int writeHexAsciiU64() {
        return UMath.writeHexAscii(asciiBuffer, 0, left);
    }

    @Benchmark
    public int decimalLengthU32() {
        int acc = 0;
        for (int i = 0; i < 64; i++) {
            acc += UMath.decimalLength(ints[i]);
        }
        return acc;
    }

    @Benchmark
    public int decimalLengthU64() {
        int acc = 0;
        for (int i = 0; i < 64; i++) {
            acc += UMath.decimalLength(longs[i]);
        }
        return acc;
    }

    @Benchmark
    public int parseU32Slice() {
        return UMath.parseU32(u32Slice, 7, 17, 10);
    }

    @Benchmark
    public long parseU64DecimalBatch() {
        long acc = 0L;
        for (int i = 0; i < 64; i++) {
            acc ^= UMath.parseU64(u64Decimals[i]);
        }
        return acc;
    }

    @Benchmark
    public int trailingZerosU8() {
        int i = index++ & 63;
        return UMath.trailingZeros((byte) ints[i]);
    }

    @Benchmark
    public int mulSaturatedU32() {
        int i = index++ & 63;
        return UMath.mulSaturated(ints[i], ints[(i + 1) & 63]);
    }

    @Benchmark
    public long u64ChainNoEscape() {
        U64 acc = U64.fromBits(left);
        for (int i = 0; i < 64; i++) {
            acc = acc.mul(u64Values[i]).add(u64Values[(i + 1) & 63]);
        }
        return acc.bits();
    }

    @Benchmark
    public U64 u64EscapeSmall() {
        return U64.fromBits(smallValue);
    }
}
