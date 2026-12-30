// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.bench;

import dev.gateguardian.umath.UArrays;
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
public class UArraysBenchmark {
    private static final int SIZE = 4096;

    private byte[] bytes;
    private short[] shorts;
    private int[] ints;
    private long[] longs;
    private byte[] bytesWork;
    private short[] shortsWork;
    private int[] intsWork;
    private int[] sortedInts;
    private long[] sortedLongs;
    private int[] intKeys;
    private long[] longKeys;

    @Setup
    public void setup() {
        Random rng = new Random(0x5EED_A88A_75L);
        bytes = new byte[SIZE];
        shorts = new short[SIZE];
        ints = new int[SIZE];
        longs = new long[SIZE];
        rng.nextBytes(bytes);
        for (int i = 0; i < SIZE; i++) {
            shorts[i] = (short) rng.nextInt();
            ints[i] = rng.nextInt();
            longs[i] = rng.nextLong();
        }
        bytesWork = new byte[SIZE];
        shortsWork = new short[SIZE];
        intsWork = new int[SIZE];
        sortedInts = ints.clone();
        sortedLongs = longs.clone();
        UArrays.sort(sortedInts);
        UArrays.sort(sortedLongs);
        intKeys = new int[64];
        longKeys = new long[64];
        for (int i = 0; i < 64; i++) {
            intKeys[i] = (i & 1) == 0 ? sortedInts[rng.nextInt(SIZE)] : rng.nextInt();
            longKeys[i] = (i & 1) == 0 ? sortedLongs[rng.nextInt(SIZE)] : rng.nextLong();
        }
    }

    @Benchmark
    public byte minU8() {
        return UArrays.min(bytes);
    }

    @Benchmark
    public int minU32() {
        return UArrays.min(ints);
    }

    @Benchmark
    public long maxU64() {
        return UArrays.max(longs);
    }

    @Benchmark
    public byte[] sortU8() {
        System.arraycopy(bytes, 0, bytesWork, 0, SIZE);
        UArrays.sort(bytesWork);
        return bytesWork;
    }

    @Benchmark
    public short[] sortU16() {
        System.arraycopy(shorts, 0, shortsWork, 0, SIZE);
        UArrays.sort(shortsWork);
        return shortsWork;
    }

    @Benchmark
    public int[] sortU32() {
        System.arraycopy(ints, 0, intsWork, 0, SIZE);
        UArrays.sort(intsWork);
        return intsWork;
    }

    @Benchmark
    public int binarySearchU32Random() {
        int acc = 0;
        for (int i = 0; i < 64; i++) {
            acc += UArrays.binarySearch(sortedInts, intKeys[i]);
        }
        return acc;
    }

    @Benchmark
    public int binarySearchU64Random() {
        int acc = 0;
        for (int i = 0; i < 64; i++) {
            acc += UArrays.binarySearch(sortedLongs, longKeys[i]);
        }
        return acc;
    }
}
