// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.bench;

import dev.gateguardian.umath.UArrays;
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
public class UArraysBenchmark {
    private static final int SIZE = 4096;
    private static final int QUERY_COUNT = 64;

    @State(Scope.Thread)
    public static class Inputs {
        private final @Unsigned byte[] bytes = new byte[SIZE];
        private final @Unsigned short[] shorts = new short[SIZE];
        private final @Unsigned int[] ints = new int[SIZE];
        private final @Unsigned long[] longs = new long[SIZE];
        private Random rng;

        @Setup
        public void setup() {
            rng = new Random(0x5EED_A88A_75L);
            rng.nextBytes(bytes);
            for (int i = 0; i < SIZE; i++) {
                shorts[i] = (short) rng.nextInt();
                ints[i] = rng.nextInt();
                longs[i] = rng.nextLong();
            }
        }
    }

    @State(Scope.Thread)
    public static class SortBuffers {
        private final @Unsigned byte[] bytesWork = new byte[SIZE];
        private final @Unsigned short[] shortsWork = new short[SIZE];
        private final @Unsigned int[] intsWork = new int[SIZE];
        private final @Unsigned short[] sameHighByte = new short[SIZE];

        @Setup
        public void setup(Inputs inputs) {
            for (int i = 0; i < SIZE; i++) {
                sameHighByte[i] = (short) (inputs.shorts[i] & 0xFF);
            }
        }
    }

    @State(Scope.Thread)
    public static class Searches {
        private @Unsigned int[] sortedInts;
        private @Unsigned long[] sortedLongs;
        private final @Unsigned int[] intKeys = new int[QUERY_COUNT];
        private final @Unsigned long[] longKeys = new long[QUERY_COUNT];

        @Setup
        public void setup(Inputs inputs) {
            sortedInts = inputs.ints.clone();
            sortedLongs = inputs.longs.clone();
            UArrays.sort(sortedInts);
            UArrays.sort(sortedLongs);
            // Continue the input sequence, alternating known hits with random keys.
            Random rng = inputs.rng;
            for (int i = 0; i < QUERY_COUNT; i++) {
                intKeys[i] = (i & 1) == 0 ? sortedInts[rng.nextInt(SIZE)] : rng.nextInt();
                longKeys[i] = (i & 1) == 0 ? sortedLongs[rng.nextInt(SIZE)] : rng.nextLong();
            }
        }
    }

    // One fixed array per type. ByteExtremaBenchmark rotates the input arrays.

    @Benchmark
    public @Unsigned byte minU8(Inputs inputs) {
        return UArrays.min(inputs.bytes);
    }

    @Benchmark
    public @Unsigned int minU32(Inputs inputs) {
        return UArrays.min(inputs.ints);
    }

    @Benchmark
    public @Unsigned long maxU64(Inputs inputs) {
        return UArrays.max(inputs.longs);
    }

    // Timing includes restoring the input in a reusable buffer.

    @Benchmark
    public @Unsigned byte[] sortU8(Inputs inputs, SortBuffers buffers) {
        System.arraycopy(inputs.bytes, 0, buffers.bytesWork, 0, SIZE);
        UArrays.sort(buffers.bytesWork);
        return buffers.bytesWork;
    }

    @Benchmark
    public @Unsigned short[] sortU16(Inputs inputs, SortBuffers buffers) {
        System.arraycopy(inputs.shorts, 0, buffers.shortsWork, 0, SIZE);
        UArrays.sort(buffers.shortsWork);
        return buffers.shortsWork;
    }

    @Benchmark
    public @Unsigned short[] sortU16SameHighByte(SortBuffers buffers) {
        System.arraycopy(buffers.sameHighByte, 0, buffers.shortsWork, 0, SIZE);
        UArrays.sort(buffers.shortsWork);
        return buffers.shortsWork;
    }

    @Benchmark
    public @Unsigned int[] sortU32(Inputs inputs, SortBuffers buffers) {
        System.arraycopy(inputs.ints, 0, buffers.intsWork, 0, SIZE);
        UArrays.sort(buffers.intsWork);
        return buffers.intsWork;
    }

    // Each invocation runs the entire batch of queries.

    @Benchmark
    public int binarySearchU32Random(Searches queries) {
        int acc = 0;
        for (int i = 0; i < QUERY_COUNT; i++) {
            acc += UArrays.binarySearch(queries.sortedInts, queries.intKeys[i]);
        }
        return acc;
    }

    @Benchmark
    public int binarySearchU64Random(Searches queries) {
        int acc = 0;
        for (int i = 0; i < QUERY_COUNT; i++) {
            acc += UArrays.binarySearch(queries.sortedLongs, queries.longKeys[i]);
        }
        return acc;
    }
}
