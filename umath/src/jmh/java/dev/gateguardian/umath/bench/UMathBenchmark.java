// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.bench;

import dev.gateguardian.umath.U8;
import dev.gateguardian.umath.UMath;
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

    @Setup
    public void setup() {
        left = 0xFEDC_BA98_7654_3210L;
        right = 0x9E37_79B9_7F4A_7C15L;
        leftByte = (byte) 200;
        rightByte = (byte) 100;
        ioBuffer = new byte[16];
        asciiBuffer = new byte[32];
        decimalField = "prefix:18446744073709551615:suffix";
        UMath.writeU64LE(ioBuffer, 1, left);
    }

    @Benchmark
    public long wrappingAddU64() {
        return UMath.wrappingAdd(left, right);
    }

    @Benchmark
    public long saturatingAddU64() {
        return UMath.saturatingAdd(left, right);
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
    public int writeAsciiU64() {
        return UMath.writeAscii(asciiBuffer, 0, left);
    }

    @Benchmark
    public U8 u8SaturatingAdd() {
        return U8.fromBits(leftByte).saturatingAdd(U8.fromBits(rightByte));
    }
}
