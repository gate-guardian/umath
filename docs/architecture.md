# Architecture and Internals

Reference documentation for the implementation choices behind **umath**'s public contracts. For usage examples, see [README.md](../README.md); for hot-path strategies and rejected micro-optimizations, see [performance.md](performance.md).

## Multi-Release Runtime Selection

`umath` targets Java 8 with zero runtime dependencies and exposes an identical public API across every release of the multi-release JAR. Baseline code lives in `umath/src/main/java`; only package-private classes are specialized in versioned source sets:

| Class | Java 8 baseline | Versioned implementation |
| --- | --- | --- |
| `UIntrinsics` | Shift/mask byte array access, native-order 2/4-byte writes, 8-byte chunked unsigned comparison | `java9` uses `VarHandle` (including native-order 2/4-byte stores) and `Arrays.compareUnsigned`; range parsing lives in `UText` |
| `U64Math` | 32-bit split products and primitive unsigned division | `java9` uses `Math.multiplyHigh` with Hacker's Delight unsigned correction; `java18` uses `Math.unsignedMultiplyHigh`, `Long.divideUnsigned`, and `Long.remainderUnsigned` |

`MemorySegment` APIs live in the separate Java 22 module `umath-ffm` so the core JAR stays loadable on Java 8 with an identical API across versions.

## Values and Primitive Operations

- Immutable value types store raw bits in primitive fields and delegate operations up to 64 bits to `UMath`.
- Keep arithmetic operands at the same width to prevent implicit sign extension during overload resolution.
- `UInts` provides two short factories per width: checked mathematical values delegate to `of(long)` and raw bit patterns delegate to `fromBits`. Parsing and limb composition live on the value classes.
- Value-type `try*` methods return empty optionals on failure. Primitive `UMath.checked*` methods return a wider signed type so the `-1` failure sentinel cannot collide with a valid all-ones result. For 64-bit operands, use `addOverflows`, `subUnderflows`, and `mulOverflows`.
- Signed offsets and differences use `int` through 32 bits and `long` above 32 bits. Leave offsets unannotated. Negating `Long.MIN_VALUE` produces the raw unsigned magnitude 2⁶³, valid only for a negative difference.
- For `UMath.sqrt(long)`, converting a perfect square to `double` and taking its correctly rounded square root recovers the integer root. Monotonicity bounds the truncated estimate between the floor root and the next integer; handle the estimate `2^32` before squaring to check for rounding up.

## `U128` Arithmetic

Both limbs are interpreted as unsigned in `hi × 2⁶⁴ + lo`:

- **Multiplication.** The low limb of a wrapping product is the low half of `a.lo * b.lo`. The high limb is the high half of that product plus both cross products, modulo 2⁶⁴. If both input high limbs are nonzero, the exact product exceeds 128 bits.
- **One-limb divisor.** Single-shot `divideToLong` divides the high limb first and computes two base-2³² quotient digits via Knuth normalization (each trial digit needs at most two corrections). `divideNormalized` is reserved for precomputed reciprocals (`V_TEN_POW_19`, `Radix.RECIPROCAL`); see [performance.md](performance.md).
- **Two-limb divisor.** `divideWide` divides half the dividend by the leading 64 normalized divisor bits and rescales. The estimate is exact or one too high; starting one lower keeps the product representable, and one remainder comparison corrects the quotient. Preserve the carry into the high limb when rounding `(2¹²⁸ − 1) / 2⁶⁴` up to `2⁶⁴`.
- **Square root.** `sqrt()` seeds integer Newton iteration with a 52-bit `Math.sqrt` upper-bound estimate shifted into range and averages with `UMath.midpoint` to prevent overflow. Since `hi² ≤ hi × 2⁶⁴ + lo`, reaching `hi` terminates the loop and keeps every `divideToLong` call within its precondition.

## Text and Binary I/O

- `U128` parsing groups digits by the largest power of the radix fitting in an unsigned `long`. Only the multiply-add between groups requires a 128-bit overflow check. For 16–32 hexadecimal digits, the final 16 digits form the low limb and any preceding digits form the high limb directly.
- Decimal groups have 19 digits after the initial group. Multiplying a nonzero high limb by 10¹⁹ fits in 64 bits only when that limb equals one. In this case, check that adding the carry from the low limb to 10¹⁹ also fits. All decimal lengths share one result construction so HotSpot can eliminate the object when the caller only uses its bits.
- All widths share the digit loops in `UText`. Decimal input uses a direct ASCII digit check, other radices use a lookup table, and non-ASCII digits fall back to `Character.digit`. The caller must bound each group to one 64-bit limb before entering the loop. Power-of-two radices format by extracting bits directly.
- Validate the full destination range before emitting any output. For two-limb binary writes, check all 16 bytes before the first store (including in `UMemory`).
- `ByteBuffer` reads and writes use absolute offsets, honor `limit`, and preserve position, limit, and byte order.

## Compiler Plugin (`umath-lint`)

- Register one javac listener per compiler task in `UMathLintPlugin`. Visit the completed type on each `ANALYZE` event because a source file may declare multiple top-level types.
- Cache scalar declaration annotations by `Element` only for the current type analysis. Check use-site annotations, array components, and warning suppression separately so that shadowed names and suppressed expressions stay independent.
- Mark raw unsigned integer bits with `@Unsigned`, including array elements and method results. Leave zero-extended values, comparison results, indices, counts, and `UMath.checked*` results signed.
- Keep both `ElementType.TYPE_USE` and `ElementType.METHOD` targets on `@Unsigned`. With compiled dependencies, javac 17 and 21 can expose the method declaration annotation while omitting the return type annotation; `UnsignedTypeResolver` checks both. For locals, inspect both the attributed type and the declaration tree to recover explicit type-use annotations.

## Build and Static Analysis

- Shared Gradle conventions live in `build-logic/` (`umath.java-conventions` and `umath.library-conventions`). All plugin and dependency versions are centralized in `gradle/libs.versions.toml`.
- `release-please` (`release-please-config.json`) manages version bumps in `gradle.properties`, `README.md`, and `.release-please-manifest.json`.
- Error Prone runs NullAway in JSpecify mode. The checked package prefix covers Java 8 sources even though `compilePackageInfo` compiles their JSpecify package annotations separately. Keep JSpecify on the compile classpath only.
- Spotless enforces Open Java Format.
