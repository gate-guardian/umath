# JMH benchmarks

The [benchmark sources](../umath/src/jmh/java/dev/gateguardian/umath/bench) run against the multi-release library. The five suites contain 65 methods and 84 cases with the default parameters. See [performance notes](performance.md) for implementation decisions and rejected optimizations.

## Choose a workload

| Suite | Cases | Workload |
| --- | ---: | --- |
| [UMathBenchmark](../umath/src/jmh/java/dev/gateguardian/umath/bench/UMathBenchmark.java) | 21 | Primitive arithmetic, bit operations, binary I/O, text conversion, and value-type allocation |
| [U128Benchmark](../umath/src/jmh/java/dev/gateguardian/umath/bench/U128Benchmark.java) | 32 | Arithmetic, matching `BigInteger` baselines, text conversion, batches, and allocation |
| [U128RadixBenchmark](../umath/src/jmh/java/dev/gateguardian/umath/bench/U128RadixBenchmark.java) | 10 | One conversion per call, cycling through 128 inputs for each combination of `bits` and `radix` |
| [UArraysBenchmark](../umath/src/jmh/java/dev/gateguardian/umath/bench/UArraysBenchmark.java) | 9 | Extrema, sorting, and binary search on fixed 4,096-element arrays |
| [ByteExtremaBenchmark](../umath/src/jmh/java/dev/gateguardian/umath/bench/ByteExtremaBenchmark.java) | 12 | One min or max per call, cycling through 64 arrays for each combination of `size` and `excludeExtremes` |

The Gradle task runs one fork with two warmups and three measurements of 250 ms each. It enables the GC profiler and writes `umath/build/results/jmh/results.txt`. Use the executable JAR on JDK 17+ to list the available cases or override parameters.

```sh
./gradlew :umath:jmh
./gradlew :umath:jmh -PjmhInclude='U128Benchmark\.u128ParseDecimal'
./gradlew :umath:jmhJar
java -jar umath/build/libs/*-jmh.jar -lp
```

## Read the results

Each score is the average time in `ns/op` for **one benchmark invocation**. The GC profiler reports allocated bytes per invocation as `gc.alloc.rate.norm` in `B/op`.

| Methods | Work per invocation |
| --- | --- |
| `*Batch*`, `decimalLengthU32`, `decimalLengthU64` | 64 values |
| `*Chain*` | 64 dependent multiply-adds |
| `binarySearch*Random` | 64 searches alternating known hits and random keys |
| `sort*` | Copy the input into a reusable array and sort it once |
| `parseU64Binary`, `parseU64Hex` | Parse one string, cycling through 64 preformatted random unsigned values |
| Other methods | One operation, including one array query for extrema |

Divide time and allocation by 64 for a per-item average in the first three rows. For comparisons, run the same benchmark sources, JDK, heap, and input parameters on both library versions. Save each run with a distinct `-rf json -rff <path>` and check the error intervals before interpreting small differences.

## Measurements

These historical comparisons used JMH 1.37, OpenJDK 25, and an Intel Core i9-13900HX. Each arrow compares two library builds using the same inputs, except for the [loop comparison](#multiply-add-loops), which compares two calling styles on one build. The [commands below](#reproduce-the-measurements) give the settings for each run.

### Array operations

The short-array sort includes copying 4,096 elements. `sortU16SameHighByte` restricts every value to its low byte.

| Benchmark | Time before → after | Allocation before → after |
| --- | ---: | ---: |
| `sortU16` | 64.37 → 7.66 µs | 256 → 10.05 KiB |
| `sortU16SameHighByte` | 36.45 → 7.06 µs | 256 → 2.03 KiB |

On the 4,096-byte random inputs, the new `min` examined 289 bytes on average and `max` examined 259. With `excludeExtremes=true`, the benchmark replaces 0 and 255 before timing. Both versions then scan every element and their timing intervals overlap.

| Input | `min` before → after | `max` before → after |
| --- | ---: | ---: |
| 128 random bytes | 24.9 → 19.0 ns | 23.3 → 19.4 ns |
| 4,096 random bytes | 645.5 → 50.1 ns | 649.7 → 44.4 ns |
| 4,096 bytes without 0 or 255 | 652.3 → 664.9 ns | 663.5 → 671.2 ns |

### Text conversion

#### Primitive parsing

`parseU64Binary` and `parseU64Hex` cycle through the same 64 random bit patterns in each run. All inputs fit in one limb, so the parser can validate the digits without testing for overflow at every step. Both versions allocated less than 0.002 B/op. The baseline varied across runs and the hexadecimal error intervals overlap in the second run.

| Run order | Binary before → after (ns/op) | Hex before → after (ns/op) |
| --- | ---: | ---: |
| Original first, 2 forks, 240 ms | 48.4 ± 1.4 → 37.1 ± 8.7 | 18.9 ± 1.4 → 12.1 ± 0.8 |
| Updated first, 2 forks, 250 ms | 51.4 ± 2.6 → 32.8 ± 1.8 | 16.9 ± 1.3 → 14.7 ± 4.2 |
| Original first, 3 forks, 300 ms | 71.9 ± 8.6 → 34.5 ± 3.2 | 22.4 ± 3.6 → 11.9 ± 0.3 |

#### `U128` parsing and formatting

The decimal batches parse 64 strings. `u128ParseDecimalBatch` consumes the low limb and `u128ParseDecimalBatchBothLimbs` consumes both. The latter's timing intervals overlap, while the allocation reduction was consistent across both batches.

| Benchmark | Time before → after | Allocation before → after |
| --- | ---: | ---: |
| `u128ParseDecimal` | 30.5 → 24.2 ns | 32 → 32 B |
| `u128ParseDecimalMax` | 40.6 → 31.4 ns | 32 → 32 B |
| `u128ParseDecimalBatch` | 1,040 → 884 ns | 2,048 → <0.03 B |
| `u128ParseDecimalBatchBothLimbs` | 1,039 → 950 ns | 2,048 → <0.03 B |
| `u128ToRadix16` | 27.98 → 11.50 ns | 125.4 → 80.9 B |
| `u128ParseRadix16Full` | 33.26 → 21.55 ns | 32 → 32 B |

`u128ToRadix16` cycles through mixed bit lengths. `U128RadixBenchmark` separates inputs with a zero high limb (`bits=64`) from inputs with two random limbs (`bits=128`). The returned string escapes to the harness. Only base 2 showed a clear speedup for two random limbs.

| Base | One limb, time before → after | One limb, allocation before → after | Two limbs, time before → after |
| --- | ---: | ---: | ---: |
| 2 | 229.6 → 24.5 ns | 188.3 → 103.9 B | 87.9 → 32.3 ns |
| 4 | 106.8 → 24.1 ns | 142.2 → 120.0 B | 44.4 → 45.4 ns |
| 8 | 68.8 → 11.7 ns | 130.6 → 64.0 B | 31.8 → 33.1 ns |
| 32 | 46.4 → 17.0 ns | 119.1 → 88.0 B | 23.6 → 22.5 ns |

### Multiply-add loops

Both variants use the **same library** for 64 steps. Carrying primitive bits between iterations lets C2 eliminate temporary objects. Both `U128` variants consume both limbs. See the [loop example](../README.md#multiply-add-loops).

| Object accumulator → primitive bits | Time per loop | Allocation per loop |
| --- | ---: | ---: |
| `u64ChainNoEscape` → `u64ChainPrimitive` | 158 → 52 ns | 1,560 → <0.01 B |
| `u128ChainNoEscape` → `u128ChainLimbs` | 205 → 107 ns | 2,048 → <0.01 B |

## Reproduce the measurements

Build the executable JAR with `./gradlew :umath:jmhJar` before running each version.

```sh
# Primitive parsing. For the first two runs use two forks and the iteration times in the table.
java -jar umath/build/libs/*-jmh.jar 'UMathBenchmark\.parseU64(Binary|Hex)$' \
  -wi 4 -i 6 -f 3 -w 300ms -r 300ms -prof gc -jvmArgs '-Xms256m -Xmx256m'

# Short-array sorting and hexadecimal conversion
java -jar umath/build/libs/*-jmh.jar 'UArraysBenchmark\.sortU16|U128Benchmark\.u128(ToRadix16|ToFixedHex|ParseRadix16)' \
  -wi 4 -i 6 -f 2 -w 300ms -r 300ms -prof gc -jvmArgs '-Xms512m -Xmx512m'

# Decimal parsing and multiply-add loops
java -jar umath/build/libs/*-jmh.jar 'u128ParseDecimal|u128Chain|u64Chain' \
  -wi 4 -i 6 -f 3 -w 270ms -r 270ms -prof gc -jvmArgs '-Xms256m -Xmx256m'

# Byte extrema and radix conversion, including decimal, hex, and base 36 controls
java -jar umath/build/libs/*-jmh.jar 'ByteExtremaBenchmark|U128RadixBenchmark|U128Benchmark\.u128To(Radix16|Radix36|Decimal)$' \
  -wi 4 -i 6 -f 2 -w 250ms -r 250ms -prof gc -jvmArgs '-Xms256m -Xmx256m'
```

Timings varied in the last group. We repeated the following cases with the new build first, adding 128-byte arrays to check the threshold. The tables use this second run for these cases.

```sh
java -jar umath/build/libs/*-jmh.jar ByteExtremaBenchmark -p size=128,4096 \
  -wi 4 -i 6 -f 2 -w 250ms -r 250ms -prof gc -jvmArgs '-Xms256m -Xmx256m'
java -jar umath/build/libs/*-jmh.jar U128RadixBenchmark -p radix=4,8 \
  -wi 4 -i 6 -f 2 -w 250ms -r 250ms -prof gc -jvmArgs '-Xms256m -Xmx256m'
```
