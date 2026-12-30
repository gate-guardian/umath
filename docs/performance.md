# Performance Notes and Rejected Optimizations

This document captures active hot-path strategies in **umath**, HotSpot C2 behavior observed in JMH benchmarks, caching trade-offs, and optimizations that were evaluated and rejected. Read it before changing hot paths so previously benchmarked dead ends are not repeated.

## Design Constraints

Every optimization must preserve:

- **Java 8 baseline** with **zero runtime dependencies** and an identical public API across multi-release JAR versions (`java9`, `java18`).
- **Standard public JDK APIs only** — no `sun.misc.Unsafe`, `jdk.internal.*`, or incubating Vector API.
- **JDK-compatible semantics**, including Unicode digit fallback in `parse*` and full destination bounds checks before writing output.
- **Benchmark-driven evidence** — verify gains with JMH (`-prof gc`); revert changes that show no measurable gain or regress hot paths.

## Adopted Optimizations

### `U128` Arithmetic and Decimal Formatting

- **Division-free `decimalLength()`.** Uses precomputed `POW10_HI[39]` / `POW10_LO[39]` tables with bit-length estimate `(exponent * 1233) >>> 12` and a single correction comparison.
- **Precomputed Möller-Granlund reciprocals only.** `divideNormalized` is reserved for static precomputed reciprocals (`V_TEN_POW_19` in `writeDecAscii` and `Radix.RECIPROCAL` in `toString(int)`). Single-shot `divideToLong` keeps Knuth base-2³² normalization.
- **52-bit `Math.sqrt` seed in `U128.sqrt()`.** Seeds Newton iteration with an upper-bound floating-point estimate shifted into range and averages via `UMath.midpoint` to avoid overflow.
- **Single-pass overflow checks.** `mulSaturated` and `mulExact` reuse computed products instead of recomputing them.
- **`ISO_8859_1` string construction.** Constructs strings from ASCII byte buffers using `StandardCharsets.ISO_8859_1` in `toString()`, `toString(int)`, and `toFixedHex()`.
- **Java 9–17 `U64Math.mulHigh`.** Uses `Math.multiplyHigh` with Hacker's Delight unsigned correction (`java18` uses `Math.unsignedMultiplyHigh`, `Long.divideUnsigned`, and `Long.remainderUnsigned`).

### Text Formatting and Parsing (`UText` / `UIntrinsics`)

- **Native-order digit-pair tables.** `DECIMAL_PAIRS` and `HEX_PAIRS` paired with `writeU16NE` / `writeU32NE` (`VarHandle` stores on Java 9+, endian-dispatched writes on Java 8).
- **8-digit decimal chunking & SWAR hex.** Formats decimal output in 8-digit chunks (`100_000_000`) and hex output 8 digits at a time via SWAR arithmetic.
- **Unified ASCII parsing fast path.** `UMath.parseU32`, `UMath.parseU64`, and `U128.parse` share a 128-entry `ASCII_DIGITS` table with `String` specialization, leading-zero stripping, and a cold `Character.digit` fallback for non-ASCII Unicode digits across all JDKs.
- **8-byte chunked unsigned comparison.** Java 8 `UIntrinsics.compareUnsigned(byte[], ...)` compares 8 bytes per step (`java9` delegates to `Arrays.compareUnsigned`).

### `UArrays` and Primitive Hot Paths

- **`min` / `max`.** Uses `^ Integer.MIN_VALUE` with `Math.min`/`Math.max` on `int[]` so x86-64 C2 auto-vectorizes via `vpminsd`/`vpmaxsd` (~4.6–4.9x faster). Uses branch-predicted `UMath.min`/`UMath.max` on `byte[]`, `short[]`, and `long[]`.
- **`sort`.** Direct unsigned counting sort with fixed-size tables for `byte[]` (`length >= 64`, 256 `int`s) and `short[]` (`length >= 2048`, 65,536 `int`s); in-place XOR + `Arrays.sort` + XOR for `int[]` and `long[]`.
- **`binarySearch`.** Classic early-exit loop with the shifted target hoisted outside the loop.
- **Branchless `trailingZeros`.** Eliminates branching for `byte` and `short` in `UMath`.

### Value-Type Caching

- **`U8`, `U16`, `U32`, `U64`.** Keep `CACHE[256]` (and `MAX` where applicable) in `fromBits`: small values are common, and cached returns eliminate escaping allocations.
- **`U128`.** Leave `U128.fromBits` uncached (`return new U128(hi, lo);`) so C2 can scalar-replace temporaries in batch division and arithmetic loops. Use `U128.ZERO`, `U128.ONE`, or `U128.MAX` directly when zero allocation for constants matters.

## Rejected Optimizations (Do Not Re-introduce)

The following approaches were benchmarked on JDK 25 x86-64 with JMH (`-prof gc`) or evaluated against repository constraints and rejected:

1. **On-the-fly Möller-Granlund reciprocal in single-shot `U128.divideToLong` / `divideWide`.**
   Computing `reciprocalWord()` per call creates a long serial dependency chain that regressed latency (`u128Div64`: ~4.8 → ~6.25 ns, `u128Div128`: ~6.8 → ~8.55 ns, `u128Div64Batch`: ~255 → ~292 ns). Keep Knuth base-2³² for single-shot division and reserve `divideNormalized` for precomputed reciprocals (`V_TEN_POW_19`, `Radix.RECIPROCAL`).

2. **XOR + `Math.min`/`Math.max` on `byte[]`, `short[]`, and `long[]` in `UArrays.min`/`max`.**
   On x86-64, C2 only auto-vectorizes `int[]` (`vpminsd`/`vpmaxsd`, ~4.6–4.9x faster). For `byte[]`, `short[]`, and `long[]`, it emits serial `cmp`+`cmov` chains that regressed ~2.3x on random input (`minU8`: ~644 → ~1579 ns, `maxU64`: ~691 → ~1578 ns) versus branch-predicted `UMath.min`/`UMath.max` (updating only ~ln(n) times).

3. **Branchless `lower_bound` loop in `UArrays.binarySearch`.**
   Losing early exit plus dependent load/`cmov` latency regressed random lookups by 1.5–2.0x (`binarySearchU32Random`: ~569 → ~880 ns, `binarySearchU64Random`: ~509 → ~1042 ns). Keep the classic early-exit loop with the shifted target hoisted outside.

4. **Uniform value-type caching (dropping `U16`/`U32`/`U64` caches OR re-adding `U128.fromBits` cache branches).**
   - Dropping `CACHE[256]`/`MAX` from `U16`, `U32`, or `U64` regressed escaping small values ~5.3x (`u64EscapeSmall`: ~0.43 ns / 0 B/op → ~2.29 ns / 24 B/op) with no scalar-replacement win in loop-carried chains (`u64ChainNoEscape` remained 1560 B/op).
   - Re-adding `ZERO`/`ONE`/`MAX` branches in `U128.fromBits` merges heap constants with `new U128(...)` into a `Phi`, blocking C2 scalar replacement in batch division (`u128Div64Batch`: 1024 → 0 B/op, `u128Div128Batch`: 1920 → 0 B/op, 1.26–1.38x faster uncached). The `u128EscapeSmall` cost (~0.34 → ~2.94 ns / 32 B/op) is an intentional trade-off.

5. **`O(n)`-buffer radix sort for `UArrays.sort(int[]/long[])`.**
   Unlike the fixed-size counting tables for `byte[]` (256 `int`s) and `short[]` (65,536 `int`s), radix sort allocates `O(n)` memory proportional to input length. Keep in-place XOR + `Arrays.sort` + XOR.

6. **Non-standard internals (`sun.misc.Unsafe`, `jdk.internal.*`, incubating Vector API).**
   Disallowed to preserve Java 8 baseline compatibility, standard-API multi-release JAR portability, and zero runtime dependencies.

## Benchmarking

Benchmarks live in `umath/src/jmh/java`. Verify changes with before/after measurements and `-prof gc`:

```sh
./gradlew :umath:jmh
./gradlew :umath:jmh -PjmhInclude='U128Benchmark\..*'
java -jar umath/build/libs/*-jmh.jar -wi 2 -i 3 -f 1 -w 250ms -r 250ms -prof gc
```
