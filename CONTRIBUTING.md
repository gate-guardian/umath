# Contributing to umath

Thanks for contributing to **umath**. This guide covers repository layout, local setup, verification, and pull request conventions.

For implementation details, see [docs/architecture.md](docs/architecture.md); for agent invariants, see [AGENTS.md](AGENTS.md).

## Repository Layout

- `umath/` — Core Java 8+ multi-release library (`java9` and `java18` specializations, JMH benchmarks in `src/jmh/java`, zero runtime dependencies)
- `umath-ffm/` — Java 22+ `MemorySegment` I/O bindings
- `umath-lint/` — javac 17+ plugin checking signed operations on `@Unsigned` primitives
- `build-logic/` — Shared Gradle convention plugins (`umath.java-conventions`, `umath.library-conventions`)
- `gradle/libs.versions.toml` — Centralized dependency and plugin version catalog
- `docs/` — Architecture internals, performance notes, and benchmarks

## Development Environment

A full build requires **JDK 22+**.

With Nix (flakes enabled), run:

```sh
nix develop
```

The shell provides JDK 25 (`JAVA_HOME`) alongside `JDK8_HOME`, `JDK17_HOME`, `JDK21_HOME`, and `JDK25_HOME` for multi-release and compiler-plugin checks. With `direnv`, `.envrc` loads it automatically.

Without Nix, point `JAVA_HOME` at JDK 22+ (or use JDK 21 to build only `:umath` and `:umath-lint`).

## Building and Verification

Run these checks before opening a pull request:

```sh
./gradlew spotlessApply   # Format Java sources with Open Java Format
./gradlew build           # Compile, lint (Error Prone + NullAway), test, and package
```

All Java sources compile with `-Xlint:all,-options -Werror`, Error Prone, and NullAway in JSpecify mode. Javadoc is checked with `-Xdoclint:all,-missing -Werror`.

### Multi-JDK Checks

When changing multi-release classes (`umath`) or annotation resolution (`umath-lint`), run tests against earlier JDKs:

```sh
./gradlew check -PtestJavaHome="$JDK8_HOME"
./gradlew check -PtestJavaHome="$JDK17_HOME"
./gradlew check -PtestJavaHome="$JDK21_HOME"
```

### Benchmarks

Benchmarks live in `umath/src/jmh/java` and compile during `check`. Run the suite, filter by name, or inspect the available parameters with the JMH JAR.

```sh
./gradlew :umath:jmh
./gradlew :umath:jmh -PjmhInclude='U128Benchmark\..*'
./gradlew :umath:jmhJar
java -jar umath/build/libs/*-jmh.jar -lp
```

See the [benchmark guide](docs/benchmarks.md) for workload sizes, comparisons, and commands. The Gradle task writes `umath/build/results/jmh/results.txt`. Before proposing micro-optimizations, read the [rejected optimizations](docs/performance.md#rejected-optimizations-do-not-re-introduce). Back every performance PR with before/after JMH results (`-prof gc`).

## Commits and Releases

This repository uses [Conventional Commits](https://www.conventionalcommits.org/) and **release-please** for changelogs and releases:

- `feat:` — new public API or capability
- `fix:` — bug fix
- `perf:` — performance improvement
- `refactor:` — restructuring without behavior change
- `test:` — test additions or updates
- `docs:` — documentation updates
- `build:` / `ci:` / `chore:` — build system, CI, or maintenance

Do not edit version numbers in `gradle.properties`, `README.md` release-please blocks, or `.release-please-manifest.json` manually; release-please manages them via Release PRs.

## Pull Requests

1. Keep changes focused and add boundary tests in `BigIntegerOracleTest`, `ValueTypesTest`, `UMathTest`, `UArraysTest`, `UMemoryTest`, or `UMathLintTest` as appropriate.
2. Run `./gradlew spotlessApply` and `./gradlew build` locally.
3. Update `README.md`, `AGENTS.md`, `docs/architecture.md`, or `docs/performance.md` when behavior, invariants, or performance trade-offs change.
4. Fill out the PR template and use a Conventional Commit title.
