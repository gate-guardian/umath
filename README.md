# umath

[![CI](https://github.com/gate-guardian/umath/actions/workflows/ci.yml/badge.svg)](https://github.com/gate-guardian/umath/actions/workflows/ci.yml)
![Java 8+](https://img.shields.io/badge/Java-8%2B-blue.svg)
![Zero Runtime Dependencies](https://img.shields.io/badge/dependencies-none-brightgreen.svg)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache_2.0-lightgrey.svg)](LICENSE)

Unsigned integer arithmetic for Java 8+ with zero runtime dependencies.

- **Primitives & value types**: raw bit helpers in `UMath`, unsigned array utilities in `UArrays`, and immutable `U8`, `U16`, `U32`, `U64`, and `U128` types.
- **Multi-release JAR**: identical public API on Java 8+, automatically accelerating hot paths on Java 9 (`VarHandle`, `Arrays.compareUnsigned`, `Math.multiplyHigh`) and Java 18 (`Math.unsignedMultiplyHigh`, unsigned 64-bit divide/remainder).
- **Safe failure modes**: explicit wrapping, saturating, exact (throwing), and `try*` (`Optional`) operations across every width.
- **Optional modules**: Java 22 `MemorySegment` I/O (`umath-ffm`) and a javac 17+ compile-time lint plugin (`umath-lint`).

## Quick Start

### Typed widths (`U8`–`U128`)

Read big-endian `U32` dimensions and keep the full 64-bit product with `mulFull`. If the count exceeds Java's signed `int` range, `tryToInt()` returns empty.

```java
import dev.gateguardian.umath.U32;
import dev.gateguardian.umath.U64;
import java.util.OptionalInt;

class ImageHeader {
    static OptionalInt capacity(byte[] header) {
        U32 width = U32.readBE(header, 0);
        U32 height = U32.readBE(header, U32.BYTES);
        U64 pixels = width.mulFull(height);
        return pixels.tryToInt();
    }
}
```

### Raw primitives (`UMath`)

When you want zero object allocation, work directly on raw primitive bits annotated with `@Unsigned`.

```java
import dev.gateguardian.umath.UMath;
import dev.gateguardian.umath.Unsigned;

class RawHeader {
    static String pixelCount(byte[] header) {
        @Unsigned int width = UMath.readU32BE(header, 0);
        @Unsigned int height = UMath.readU32BE(header, Integer.BYTES);
        @Unsigned long pixels = UMath.mulFull(width, height);
        return UMath.toUnsignedString(pixels);
    }
}
```

> [!TIP]
> Overload resolution picks the operation width from the operand types. For 8-bit division on `byte b`, write `UMath.div(b, (byte) 2)`. Passing an untyped `2` selects the 32-bit overload and sign-extends `b`; widen explicitly with `UMath.toUnsignedInt(b)` when needed.

### Concise factories (`UInts`)

Statically import `UInts` for two short factories per width:

- **Checked values**: `u32(42)` delegates to `U32.of(42)`. Every value factory accepts `long` and throws `IllegalArgumentException` if out of range.
- **Raw bit patterns**: `u64Bits(-1L)` delegates to `U64.fromBits(-1L)` (2⁶⁴ − 1). Bit factories accept same-width raw bits; `u128Bits(high, low)` takes two `long`s.

```java
import static dev.gateguardian.umath.UInts.u32;
import static dev.gateguardian.umath.UInts.u32Bits;

import dev.gateguardian.umath.U32;
import dev.gateguardian.umath.U64;
import dev.gateguardian.umath.Unsigned;

class Sizes {
    static final U64 HD_PIXELS = u32(1920).mulFull(u32(1080));

    static U32 width(@Unsigned int bits) {
        return u32Bits(bits);
    }
}
```

## Core Operations

### Conversions

Parse decimal text with `U128.parse(text)`. Combine two `U64` limbs with `U128.fromParts(high, low)` and inspect them with `high()` and `low()`.

Lossless widenings return the target type directly. When narrowing, `tryTo*` returns an empty optional on overflow, and `truncateTo*` keeps the low bits.

| Operation | Example | Result |
| --- | --- | --- |
| Lossless widening | `U32.MAX.toU64()` | `U64` (4294967295) |
| Convert to primitive | `U8.MAX.toShort()` | `short` (255) |
| Checked narrowing | `U32.MAX.tryToInt()`, `U32.MAX.tryToU16()` | Empty `OptionalInt`, `Optional<U16>` |
| Truncating narrowing | `U32.MAX.truncateToU16()` | `U16.MAX` |
| Raw bit pattern | `U32.MAX.bits()` | `int` (`-1`) |

### Overflow and Error Handling

`add`, `sub`, and `mul` wrap at the operand width. For exact products without overflow, `U8`–`U64` provide `mulFull`, returning double the width.

| Policy | Example | Result |
| --- | --- | --- |
| Wrapping | `U64.MAX.add(U64.ONE)` | `U64.ZERO` |
| Saturating | `U64.MAX.addSaturated(U64.ONE)` | `U64.MAX` |
| Exact (throwing) | `U64.MAX.addExact(U64.ONE)` | `ArithmeticException` |
| Try (`Optional`) | `U64.MAX.tryAdd(U64.ONE)` | Empty `Optional<U64>` |

Value-type `try*` methods return empty optionals on failure (`tryDiv`/`tryRem` on divide-by-zero; `tryShl`/`tryShr` when shift distance is outside `[0, BITS)`).

Primitive `UMath.checked*` methods widen 8/16-bit results to `int` and 32-bit results to `long` so the `-1` sentinel cannot collide with a valid all-ones result (e.g., `UMath.checkedAdd(-2, 1)` is `4294967295L`, while `UMath.checkedAdd(-1, 1)` is `-1L`). For 64-bit operands, use `addOverflows`, `subUnderflows`, and `mulOverflows`.

### Signed Offsets and Differences

`addSaturated` treats both operands as unsigned. When an offset may be negative, use `offsetSaturated` to clamp or `tryOffset` to reject out-of-range results.

| Operation | Value type | Primitive | Result |
| --- | --- | --- | --- |
| Apply signed offset | `u64(100).offsetSaturated(-24)` | `UMath.offsetSaturated(100L, -24)` | 76 |
| Clamp on underflow | `u64(10).offsetSaturated(-20)` | `UMath.offsetSaturated(10L, -20)` | 0 |
| Reject out-of-range | `u64(10).tryOffset(-20)` | — | Empty `Optional<U64>` |
| Signed difference | `u64(10).trySignedDiff(u64(30))` | — | `OptionalLong` (−20) |
| Absolute difference | `u64(10).absDiff(u64(30))` | `UMath.absDiff(10L, 30L)` | 20 |

`a.trySignedDiff(b)` computes `a - b`. `U8`–`U32` use `int` offsets and `OptionalInt` differences; `U64` and `U128` use `long` offsets and `OptionalLong` differences.

### Comparisons and Bit Operations

| Operation | Example | Result |
| --- | --- | --- |
| Unsigned comparison | `u32(7).ge(u32(4)) && u32(7).lt(u32(8))` | `true` |
| Shifts (logical right) | `U8.ONE.shl(7).shr(1)` | 64 |
| Leading / trailing zeros | `u8(12).leadingZeros()`, `u8(12).trailingZeros()` | 4, 2 |
| Power-of-two test | `u32(16).isPow2()` | `true` |
| Next power of two | `u32(17).nextPow2()` | 32 |

`lt`, `le`, `gt`, and `ge` map to `<`, `<=`, `>`, and `>=`. `nextPow2()` throws `ArithmeticException` on overflow; `tryNextPow2()` returns empty.

### Roots, Logs, and Multiples

| Operation | Value type | Primitive | Result |
| --- | --- | --- | --- |
| Integer square root | `U64.MAX.sqrt()` | `UMath.sqrt(-1L)` | 4294967295 |
| Base-2 logarithm | `u32(1024).log2()` | `UMath.log2(1024)` | 10 |
| Base-10 logarithm | `u32(999).log10()` | `UMath.log10(999)` | 2 |
| Multiple test | `u32(12).isMultipleOf(u32(4))` | `UMath.isMultipleOf(12, 4)` | `true` |
| Round up to multiple | `u32(13).nextMultipleOf(u32(4))` | `UMath.nextMultipleOf(13, 4)` | 16 |

Roots and logarithms round down. `sqrt()` preserves width (`sqrt(0) == 0`). `log2()` and `log10()` return `int` and throw `ArithmeticException` for zero. `isMultipleOf` allows zero, with zero being the only multiple of zero.

### Binary I/O, Text Formatting, and Arrays

- `U16`–`U128` expose `readBE`/`writeBE` and `readLE`/`writeLE`; `UMath` and `UMemory` include the width (e.g., `readU32BE`). `ByteBuffer` operations use absolute offsets, honor `limit`, and preserve position, limit, and byte order.
- `writeDecAscii` emits `decimalLength()` ASCII digits. `writeHexAscii` emits fixed-width lowercase hex (`2 * BYTES` bytes, preserving leading zeros). All text writes and 16-byte `U128` binary writes validate the full destination range before writing.
- `UArrays.binarySearch` uses the same unsigned order as `sort`, returning the matching index or `-insertionPoint - 1` (absolute indices even for subranges).

### Multiply-add loops

For a hot loop computing `acc = acc.mul(factor).add(term)`, keeping primitive bits between iterations can help HotSpot eliminate temporary objects. For 64 bits, use `UMath.add(UMath.mul(acc, factor.bits()), term.bits())` with an `@Unsigned long` accumulator. For 128 bits, keep both limbs and use the value type inside the loop.

```java
import dev.gateguardian.umath.U128;
import dev.gateguardian.umath.Unsigned;

class Polynomial {
    // Coefficients are ordered from highest to lowest degree. Arithmetic wraps modulo 2^128.
    static U128 evaluate(U128 x, U128[] coefficients) {
        @Unsigned long hi = 0L;
        @Unsigned long lo = 0L;
        for (U128 coefficient : coefficients) {
            U128 next = U128.fromBits(hi, lo).mul(x).add(coefficient);
            hi = next.highBits();
            lo = next.lowBits();
        }
        return U128.fromBits(hi, lo);
    }
}
```

The returned value can still allocate. See the [multiply-add benchmarks](docs/benchmarks.md#multiply-add-loops) for the measured cost of both loop styles.

## Modules

The core artifact is a multi-release JAR with an identical public API on every JDK. Java 9+ enables `VarHandle` array access, `Arrays.compareUnsigned`, and `Math.multiplyHigh` (number parsing uses a unified ASCII fast path on all JDKs). Java 18+ adds `Math.unsignedMultiplyHigh` and JDK unsigned 64-bit division/remainder. Add `umath-ffm` only when you need `MemorySegment` support.

<!-- x-release-please-start-version -->
| Coordinate | Minimum | JPMS module |
| --- | --- | --- |
| `implementation("dev.gateguardian:umath:1.0.0")` | Java 8 | `dev.gateguardian.umath` |
| `implementation("dev.gateguardian:umath-ffm:1.0.0")` | Java 22 | `dev.gateguardian.umath.ffm` |
| `annotationProcessor("dev.gateguardian:umath-lint:1.0.0")` | javac 17 | `dev.gateguardian.umath.lint` |
<!-- x-release-please-end -->

### Foreign Memory (`umath-ffm`)

`umath-ffm` depends transitively on `umath` (`requires dev.gateguardian.umath.ffm;`). Offsets are in bytes and unaligned access is supported.

```java
import dev.gateguardian.umath.U128;
import dev.gateguardian.umath.ffm.UMemory;
import java.lang.foreign.MemorySegment;

class Packet {
    static U128 roundTrip(U128 value) {
        MemorySegment segment = MemorySegment.ofArray(new byte[17]);
        UMemory.writeU128BE(segment, 1, value);
        return UMemory.readU128BE(segment, 1);
    }
}
```

### Compile-Time Lint (`umath-lint`)

Adding `umath-lint` to Gradle `annotationProcessor` or javac `-processorpath` activates the plugin automatically with severity `error`. Override it with `warn` or `off`:

```kotlin
tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-Xplugin:UMathLint warn")
}
```

The plugin inspects `@Unsigned` values returned directly from library methods (e.g., `UMath.parseU32("4294967295") < 0` or `UMath.div(UMath.parseU8("255"), 2)`). Annotate local variables explicitly with `@Unsigned` to retain checks (`@Unsigned byte[]` annotates array elements). Zero-extended values, comparison results, indices, counts, and `UMath.checked*` results remain signed.

Suppress all rules with `@SuppressWarnings("umath")` or a single rule by name:

| Rule | Flags |
| --- | --- |
| `umath:signed-comparison` | `<`, `<=`, `>`, `>=` |
| `umath:signed-division` | `/`, `%`, `/=`, `%=` |
| `umath:signed-right-shift` | `>>`, `>>=`, and `>>>`/`>>>=` on `byte` or `short` |
| `umath:implicit-sign-extension` | Implicit sign extension in assignments, returns, calls, or mixed arithmetic (zero-extension masks like `b & 0xFF` are allowed) |
| `umath:signed-string-concat` | String `+`, `+=`, and `String.valueOf` |

## Building and Verification

A full build requires **JDK 22+**. With Nix, run `nix develop` for a JDK 25 environment with JDK 8, 17, 21, and 25 available. On JDK 21, build the core and lint modules directly with `./gradlew :umath:build :umath-lint:build`.

```sh
./gradlew spotlessApply  # Format Java sources (Open Java Format)
./gradlew spotlessCheck  # Verify formatting only
./gradlew clean build    # Compile, lint (Error Prone + NullAway), test, and package

# Run eligible tests on older JDKs
./gradlew check -PtestJavaHome="$JDK8_HOME"
./gradlew check -PtestJavaHome="$JDK17_HOME"
./gradlew check -PtestJavaHome="$JDK21_HOME"
```

## Documentation

- [Architecture & Internals](docs/architecture.md) — MR-JAR dispatch, `U128` algorithms, I/O contracts, and `umath-lint` design.
- [Performance Notes](docs/performance.md) — active optimizations, C2/JMH trade-offs, and rejected micro-optimizations.
- [Benchmarks](docs/benchmarks.md) — JMH workloads, measurement units, and performance comparisons.
- [Contributing](CONTRIBUTING.md) — repository layout, commit conventions, and PR workflow.
- [AGENTS.md](AGENTS.md) — concise guide and invariants for coding agents.

## License

[Apache License, Version 2.0](LICENSE)
