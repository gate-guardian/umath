# Working on umath

Keep public behavior and Java examples in [README.md](README.md). This guide covers the implementation decisions behind those contracts.

## Core and runtime selection

`umath` targets Java 8 with no runtime dependencies. Keep the public API identical across releases of the multi-release JAR. Put the baseline implementation in `umath/src/main/java` and specialize only package-private classes in the versioned source sets.

| Class | Java 8 baseline | Versioned implementation |
| --- | --- | --- |
| `UnsignedIntrinsics` | Shift and mask byte arrays, compare slices, parse digit ranges | `java9` uses `VarHandle`, `Arrays.compareUnsigned` and the JDK range parsers |
| `UnsignedLongMath` | Split products at 32 bits and divide using primitive arithmetic | `java18` uses `Math.unsignedMultiplyHigh`, `Long.divideUnsigned` and `Long.remainderUnsigned` |

Keep `MemorySegment` signatures in the separate Java 22 module `umath-ffm`. This keeps the core loadable on Java 8 and preserves the public API across JAR versions.

## Values and primitive operations

- Store immutable values in primitive fields. Delegate operations up to 64 bits to `UMath`. Keep arithmetic operands at the same width to avoid implicit sign extension during overload resolution.
- Keep `Unsigned` as a pair of short factories per width. Delegate checked mathematical values to `of(long)` and exact-width bit patterns to `fromBits`. Parsing and combining typed limbs belong to the value classes.
- Value-type `try*` methods return empty optionals on failure. Primitive `UMath.checked*` results need a wider type so the failure sentinel `-1` cannot collide with a valid all-ones result. For 64-bit operands use the overflow predicates.
- Signed offsets and differences use `int` through 32 bits and `long` above 32 bits. Leave offsets unannotated. Negating `Long.MIN_VALUE` yields the raw unsigned magnitude 2⁶³, valid for a negative difference only.
- For `UMath.isqrt(long)`, converting a perfect square to `double` and taking its correctly rounded square root recovers the integer root. Monotonicity bounds the truncated estimate between the floor root and the next integer. Handle the estimate 2³² before squaring it to check for rounding up.

## U128 arithmetic

Interpret both limbs as unsigned in `hi × 2⁶⁴ + lo`.

- **Multiplication.** The low limb of a wrapping product is the low half of `a.lo * b.lo`. Its high limb is the high half of that product plus both cross products, modulo 2⁶⁴. If both input high limbs are nonzero, the exact product exceeds 128 bits.
- **One-limb divisor.** Divide the high limb first. Its remainder is smaller than the divisor, which is the precondition for `divideToLong` to produce a one-limb quotient. It normalizes the divisor and computes two base-2³² quotient digits. Each trial digit needs at most two corrections.
- **Two-limb divisor.** `divideWide` divides half the dividend by the leading 64 normalized divisor bits and rescales. The estimate is exact or one too high. Starting one lower keeps the product representable, and one remainder comparison suffices to correct the quotient. Preserve the carry into the high limb when rounding up (2¹²⁸ − 1) / 2⁶⁴ to 2⁶⁴.
- **Square root.** Start integer Newton iteration at the largest possible root for the input bit length. Average the estimate and quotient with `UMath.midpoint` to avoid overflow. Since `hi² <= hi × 2⁶⁴ + lo`, reaching `hi` is sufficient to stop and keeps every call to `divideToLong` within its precondition.

## Text and binary I/O

For `U128` parsing, group digits by the largest power of the radix that fits in an unsigned `long`. Only the multiply-add between groups needs a 128-bit overflow check. For power-of-two radices, format by extracting bits directly.

Decimal output uses groups of 19 digits because 10¹⁹ fits in an unsigned `long`. Only the leading group has variable width. For a single limb, `UnsignedText.decimalLength` estimates the digit count from the bit length and corrects it with one comparison against a power of ten.

Check the exact destination range before emitting any text. For two-limb binary writes, check all 16 bytes before the first store, including in `UnsignedMemory`. Use absolute `ByteBuffer` offsets, honor the limit and preserve position and byte order.

## Compiler integration

Register one javac listener per compiler task in `umath-lint`. Visit the completed type on each `ANALYZE` event because a source file can contain multiple top-level declarations.

Mark raw integer bits with `@Unsigned`, including array elements and method results. Leave zero-extended Java values, comparison results, indexes, counts and `UMath.checked*` results signed.

Keep both `TYPE_USE` and `METHOD` targets. With compiled dependencies, javac 17 and 21 can expose the method declaration annotation while omitting the return type annotation. Check both in `UnsignedTypeResolver`. For locals, check the attributed type and the declaration tree to recover explicit type-use annotations.

## Build and verification

Shared build logic lives in `build-logic/` (`umath.java-conventions` and `umath.library-conventions`), and all plugin and dependency versions are centralized in `gradle/libs.versions.toml`. Releases and version bumps in `gradle.properties` are managed by `release-please` (`release-please-config.json`).

Use the Gradle wrapper. The full build needs JDK 22+ and `nix develop` provides JDK 25. See [README.md](README.md) for the JDK matrix and JMH commands.

Run `./gradlew spotlessApply` to apply Open Java Format. Error Prone runs NullAway in JSpecify mode. The checked package prefix covers the Java 8 sources even though `compilePackageInfo` compiles their JSpecify package annotations separately. Keep JSpecify on the compile classpath only.

| Change | Relevant checks |
| --- | --- |
| Arithmetic, conversion or I/O | `./gradlew :umath:check` runs the core tests against the assembled JAR. Use `BigIntegerOracleTest` for arithmetic boundaries and `ValueTypesTest` for conversions and write bounds. |
| Benchmarks | Keep benchmarks in `umath/src/jmh/java`. The JMH plugin builds an executable multi-release JAR. Use `./gradlew :umath:jmh` to run it. |
| Multi-release implementation | Run the core tests with `-PtestJavaHome` targeting JDK 8, 17 and 21 to exercise the baseline, Java 9 and Java 18 paths respectively. |
| Foreign memory | `./gradlew :umath-ffm:test` covers heap and native segments, unaligned access and short destinations. |
| Annotations or javac diagnostics | `./gradlew :umath-lint:test` compiles clients against the core JAR. Exercise javac 17, 21 and 25 when changing annotation resolution. |
| Public API or Javadoc | `./gradlew build` runs checks and packages the libraries, sources and Javadoc. |
