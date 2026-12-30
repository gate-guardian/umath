// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.bench;

import dev.gateguardian.umath.U128;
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
public class U128RadixBenchmark {
    @Param({"2", "4", "8", "32", "36"})
    public int radix;

    @Param({"64", "128"})
    public int bits;

    private U128[] values;
    private int index;

    @Setup
    public void setup() {
        Random rng = new Random(0x5EED_128L);
        values = new U128[128];
        for (int i = 0; i < values.length; i++) {
            values[i] = U128.fromBits(bits == 128 ? rng.nextLong() : 0L, rng.nextLong());
        }
    }

    @Benchmark
    public String format() {
        return values[index++ & 127].toString(radix);
    }
}
