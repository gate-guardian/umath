# AGENTS.md

Java 8+ unsigned integer library (`umath`), Java 22 foreign memory bindings (`umath-ffm`), and javac 17+ lint plugin (`umath-lint`).

## Repository Map

| Path | Purpose |
| --- | --- |
| `umath/` | Core MR-JAR library (`src/main/java`, `java9`, `java18`, `src/jmh/java`) |
| `umath-ffm/` | Java 22+ `MemorySegment` I/O (`UMemory`) |
| `umath-lint/` | javac 17+ plugin checking signed ops on `@Unsigned` (`UMathLintPlugin`) |
| `build-logic/` | Shared Gradle convention plugins |
| `gradle/libs.versions.toml` | Centralized dependency and plugin versions |
| `docs/` | [architecture.md](docs/architecture.md) and [performance.md](docs/performance.md) |

## Commands

Full builds require JDK 22+. Prefix commands with `nix develop --command` when not already in the Nix shell (provides JDK 8, 17, 21, and 25 via `$JDK*_HOME`).

```sh
./gradlew spotlessApply                     # Format Java (Open Java Format)
./gradlew clean build                       # Compile, Error Prone + NullAway, test, package
./gradlew check -PtestJavaHome="$JDK8_HOME" # Also run with $JDK17_HOME, $JDK21_HOME
./gradlew :umath:jmh                        # Run JMH suite (results in umath/build/results/jmh/)
```

## Non-Negotiable Invariants

- **Java 8 baseline & zero runtime deps** for `umath`. Keep public APIs identical across MR-JAR versions; specialize only package-private classes (`UIntrinsics`, `U64Math`) in `java9`/`java18`.
- **Standard public JDK APIs only** — no `sun.misc.Unsafe`, `jdk.internal.*`, or incubating Vector API.
- **Isolate `MemorySegment`** inside `umath-ffm` so `umath` remains loadable on Java 8.
- **Strict compilation**: `-Xlint:all,-options -Werror`, Error Prone, NullAway (JSpecify compile-only), `-Xdoclint:all,-missing -Werror`, and Spotless Open Java Format.
- **`@Unsigned` placement & targets**: keep both `TYPE_USE` and `METHOD` targets; annotate raw unsigned bits (including array elements and return types) and leave zero-extended values, comparisons, indices, counts, and `UMath.checked*` results signed.
- **Safe I/O**: validate the full destination range before emitting any bytes (including all 16 bytes for `U128` / `UMemory`). Use absolute `ByteBuffer` offsets and preserve position, limit, and byte order.
- **Value-type caching**: keep `CACHE[256]` (and `MAX`) in `U8`–`U64`; leave `U128.fromBits` uncached to preserve C2 scalar replacement.
- **Do not hand-edit versions** in `gradle.properties`, `README.md` release-please blocks, or `.release-please-manifest.json`.

## Verification Matrix

| Change area | Command & key tests |
| --- | --- |
| Arithmetic, conversion, text/binary I/O | `./gradlew :umath:check` (`BigIntegerOracleTest`, `ValueTypesTest`, `UMathTest`) |
| Unsigned array algorithms | `./gradlew :umath:check` (`UArraysTest`) |
| Multi-release implementations | `./gradlew check -PtestJavaHome="$JDK8_HOME"` (and `$JDK17_HOME`, `$JDK21_HOME`) |
| Foreign memory (`umath-ffm`) | `./gradlew :umath-ffm:test` (`UMemoryTest`) |
| Annotations / javac diagnostics | `./gradlew :umath-lint:test` (`UMathLintTest` on javac 17, 21, 25) |
| Public API or Javadoc | `./gradlew build` |
| Hot-path performance | `./gradlew :umath:jmh` (compare with `-prof gc`) |

## Deeper Guides

- Read [docs/architecture.md](docs/architecture.md) before modifying `U128` math, `UText`/`UIntrinsics`/`U64Math`, `umath-lint`, or build conventions.
- Read [docs/performance.md](docs/performance.md) **before changing any hot path** — it documents C2 behavior, caching trade-offs, and rejected optimizations.
- Keep user-facing API examples in [README.md](README.md) and contributor workflow in [CONTRIBUTING.md](CONTRIBUTING.md).
