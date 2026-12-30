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
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Thread)
public class ByteExtremaBenchmark {
    @Param({"16", "256", "4096"})
    public int size;

    @Param({"false", "true"})
    public boolean excludeExtremes;

    private @Unsigned byte[][] inputs;
    private int index;

    @Setup
    public void setup() {
        Random rng = new Random(0xA88A_75L);
        inputs = new byte[64][size];
        for (byte[] input : inputs) {
            rng.nextBytes(input);
            if (excludeExtremes) {
                for (int i = 0; i < size; i++) {
                    if (input[i] == 0 || input[i] == -1) {
                        input[i] = 100;
                    }
                }
            }
        }
    }

    @Benchmark
    public @Unsigned byte min() {
        return UArrays.min(inputs[index++ & 63]);
    }

    @Benchmark
    public @Unsigned byte max() {
        return UArrays.max(inputs[index++ & 63]);
    }
}
