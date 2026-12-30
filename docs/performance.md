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
- **Precomputed Möller-Granlund reciprocals only.** `divideNormalized` uses `V_TEN_POW_19` in `writeDecAscii` and `Radix.RECIPROCAL` in `toString(int)`. For each normalized divisor `d`, the lazy radix initializer computes the reciprocal once with `divideToLong(~d, -1L, d)`. This reuses the existing two-limb division and removes a separate 256-entry lookup table.
- **52-bit `Math.sqrt` seed in `U128.sqrt()`.** Seeds Newton iteration with an upper-bound floating-point estimate shifted into range and averages via `UMath.midpoint` to avoid overflow.
- **Single-pass overflow checks.** Exact, saturated, and optional operations share the carry, borrow, and product checks for each operation. The private helpers return `null` on overflow or underflow. Only the `try*` methods construct an `Optional`.
- **`ISO_8859_1` string construction.** Constructs strings from ASCII byte buffers using `StandardCharsets.ISO_8859_1` in `toString()`, `toString(int)`, and `toFixedHex()`.
- **Java 9–17 `U64Math.mulHigh`.** Uses `Math.multiplyHigh` with Hacker's Delight unsigned correction (`java18` uses `Math.unsignedMultiplyHigh`, `Long.divideUnsigned`, and `Long.remainderUnsigned`).

### Text Formatting and Parsing (`UText` / `UIntrinsics`)

- **Native-order digit-pair tables.** `DECIMAL_PAIRS` and `HEX_PAIRS` paired with `writeU16NE` / `writeU32NE` (`VarHandle` stores on Java 9+, endian-dispatched writes on Java 8).
- **8-digit decimal chunking & SWAR hex.** Formats decimal output in 8-digit chunks (`100_000_000`) and hex output 8 digits at a time via SWAR arithmetic.
- **`U128` hexadecimal conversion.** For 16–32 hex digits, parse the last 16 directly into the low limb and the remaining digits into the high limb. Shorter inputs use the single-group parser. Longer inputs retain overflow checks and Unicode digit handling. `toString(16)` uses `Long.toHexString` for one limb and the SWAR writer for two, skipping padding at string construction. Keep `toFixedHex()` on its constant-width path.
- **`U128` binary formatting.** For two limbs, expand each byte into eight ASCII digits with one multiply, a shift, a mask, and an OR. The high limb is padded to a multiple of eight digits in the temporary buffer. String construction skips this padding. For one limb, use `Long.toBinaryString` and `Long.toOctalString` for bases 2 and 8. Bases 4 and 32 use direct bit extraction even when the input fits in a signed `long`.
- **Shared digit loops.** `UMath.parseU32`, `UMath.parseU64`, and `U128.parse` specialize the inner digit loops for `String`. Other `CharSequence` implementations use the same grouping and overflow checks without copying the input. Both paths accept Unicode digits via `Character.digit`.
- **Primitive parsing.** Up to ten decimal digits fit in a `long`, so `parseU32` checks the result once. For `parseU64`, the first 19 decimal digits always fit and the twentieth requires a prefix and final-digit check. For other radices, skip per-digit overflow checks when `digitCount × ceil(log2(radix))` fits the destination width. Longer inputs still need validation one digit at a time because leading zeros may be non-ASCII.
- **`U128` decimal parsing.** Keep the 19-digit group width constant and construct the result once after processing all groups. This lets C2 eliminate the result object when a loop reads the limbs immediately. Unrolling the digit loop four digits at a time made the compiled parser too large to inline in the batch benchmark and brought back 2,048 B of allocations per 64 values.
- **8-byte chunked unsigned comparison.** Java 8 `UIntrinsics.compareUnsigned(byte[], ...)` compares 8 bytes per step (`java9` delegates to `Arrays.compareUnsigned`).

### `UArrays` and Primitive Hot Paths

- **`min` / `max`.** Uses `^ Integer.MIN_VALUE` with `Math.min`/`Math.max` on `int[]` so x86-64 C2 auto-vectorizes via `vpminsd`/`vpmaxsd` (~4.6–4.9x faster). Uses branch-predicted `UMath.min`/`UMath.max` on short byte ranges, `short[]`, and `long[]`.
- **Byte ranges of 128 elements or more.** Stop at the first 0 for `min` or 255 for `max`. Check the initial element and then only new minima or maxima. Random bytes typically reach the relevant extreme within a few hundred elements. Ranges without it still require a full scan. Checking once per block of 128 elements slowed down full scans in JMH.
- **`sort`.** Use direct unsigned counting sort for `byte[]` of at least 64 elements and `short[]` above 8,192 elements. Use in-place XOR + `Arrays.sort` + XOR for fewer than 64 bytes, fewer than 2,048 shorts, and all `int[]` and `long[]` ranges.
- **`short[]` with 2,048–8,192 elements.** Count both bytes in one scan using two 256-entry tables. If the high byte is constant, emit the low-byte counts directly. Otherwise sort by low byte into at most 16 KiB of scratch space, then stably scatter by high byte into the original slice. This avoids a 256 KiB counting table. Extending the two passes to larger ranges slowed down sorted and duplicate-heavy inputs in JMH.
- **`binarySearch`.** Classic early-exit loop with the shifted target hoisted outside the loop.
- **Branchless `trailingZeros`.** Eliminates branching for `byte` and `short` in `UMath`.

### Value-Type Caching

- **`U8`, `U16`, `U32`, `U64`.** Keep `CACHE[256]` (and `MAX` where applicable) in `fromBits`: small values are common, and cached returns eliminate escaping allocations.
- **`U128`.** Leave `U128.fromBits` uncached (`return new U128(hi, lo);`) so C2 can scalar-replace temporaries in batch division and arithmetic loops. Use `U128.ZERO`, `U128.ONE`, or `U128.MAX` directly when zero allocation for constants matters.

## Rejected Optimizations (Do Not Re-introduce)

The following approaches were benchmarked on JDK 25 x86-64 with JMH (`-prof gc`) or evaluated against repository constraints and rejected:

1. **On-the-fly Möller-Granlund reciprocal in single-shot `U128.divideToLong` / `divideWide`.**
   Computing the reciprocal on every call increased latency (`u128Div64` went from ~4.8 to ~6.25 ns, `u128Div128` from ~6.8 to ~8.55 ns, and `u128Div64Batch` from ~255 to ~292 ns). Keep Knuth base-2³² for single-shot division and reserve `divideNormalized` for precomputed reciprocals (`V_TEN_POW_19`, `Radix.RECIPROCAL`).

2. **XOR + `Math.min`/`Math.max` on `byte[]`, `short[]`, and `long[]` in `UArrays.min`/`max`.**
   On x86-64, C2 only auto-vectorizes `int[]` (`vpminsd`/`vpmaxsd`, ~4.6–4.9x faster). For `byte[]`, `short[]`, and `long[]`, it emits serial `cmp`+`cmov` chains that regressed ~2.3x on random input (`minU8`: ~644 → ~1579 ns, `maxU64`: ~691 → ~1578 ns) versus branch-predicted `UMath.min`/`UMath.max` (updating only ~ln(n) times).

3. **Branchless `lower_bound` loop in `UArrays.binarySearch`.**
   Losing early exit plus dependent load/`cmov` latency regressed random lookups by 1.5–2.0x (`binarySearchU32Random`: ~569 → ~880 ns, `binarySearchU64Random`: ~509 → ~1042 ns). Keep the classic early-exit loop with the shifted target hoisted outside.

4. **Uniform value-type caching (dropping `U16`/`U32`/`U64` caches OR re-adding `U128.fromBits` cache branches).**
   - Dropping `CACHE[256]`/`MAX` from `U16`, `U32`, or `U64` regressed escaping small values ~5.3x (`u64EscapeSmall`: ~0.43 ns / 0 B/op → ~2.29 ns / 24 B/op) with no scalar-replacement win in loop-carried chains (`u64ChainNoEscape` remained 1560 B/op).
   - Re-adding `ZERO`/`ONE`/`MAX` branches in `U128.fromBits` merges heap constants with `new U128(...)` into a `Phi`, blocking C2 scalar replacement in batch division (`u128Div64Batch`: 1024 → 0 B/op, `u128Div128Batch`: 1920 → 0 B/op, 1.26–1.38x faster uncached). The `u128EscapeSmall` cost (~0.34 → ~2.94 ns / 32 B/op) is an intentional trade-off.

5. **`O(n)`-buffer radix sort for `UArrays.sort(int[]/long[])`.**
   A temporary array proportional to the entire input would increase peak memory for large sorts. Keep in-place XOR + `Arrays.sort` + XOR. The short radix sort caps the temporary array at 8,192 elements.

6. **Non-standard internals (`sun.misc.Unsafe`, `jdk.internal.*`, incubating Vector API).**
   Disallowed to preserve Java 8 baseline compatibility, standard-API multi-release JAR portability, and zero runtime dependencies.

## Benchmarking

See the [JMH benchmark guide](benchmarks.md) for suite filters, workload sizes, and reproduction commands. The measurements cover [array operations](benchmarks.md#array-operations), [text conversion](benchmarks.md#text-conversion), and [multiply-add loops](benchmarks.md#multiply-add-loops).
