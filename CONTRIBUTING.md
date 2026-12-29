# Contributing to umath

Thank you for your interest in contributing to **umath**. This guide covers the repository layout, local development setup, verification steps, and pull request conventions.

For deeper implementation invariants, arithmetic details, and module-specific test guidance, see [AGENTS.md](AGENTS.md).

## Repository Layout

- `umath/` — Core Java 8+ multi-release library (`java9` and `java18` versioned implementations, JMH benchmarks in `src/jmh/java`, zero runtime dependencies)
- `umath-ffm/` — Java 22+ `MemorySegment` I/O bindings
- `umath-lint/` — javac 17+ compiler plugin checking signed operations on `@Unsigned` primitives
- `build-logic/` — Shared Gradle convention plugins (`umath.java-conventions`, `umath.library-conventions`)
- `gradle/libs.versions.toml` — Centralized dependency and plugin version catalog

## Development Environment

A full build requires **JDK 22+**.

If you use Nix (with flakes enabled), run:

```sh
nix develop
```

The Nix shell provides JDK 25 (`JAVA_HOME`) alongside `JDK8_HOME`, `JDK17_HOME`, `JDK21_HOME`, and `JDK25_HOME` for multi-release and compiler-plugin verification. With `direnv`, `.envrc` loads this environment automatically.

Without Nix, ensure JDK 22+ is active on `JAVA_HOME` (or use JDK 21 to build only `:umath` and `:umath-lint`).

## Building and Verifying Changes

Run the full verification suite before opening a pull request:

```sh
./gradlew spotlessApply   # Format Java sources with Open Java Format
./gradlew build           # Compile, lint (Error Prone + NullAway), test, check formatting, and package
```

All Java code is compiled with `-Xlint:all,-options -Werror`, Error Prone, and NullAway in JSpecify mode, and Javadoc is checked with `-Xdoclint:all,-missing -Werror`.

### Multi-JDK Verification

When changing multi-release implementations (`umath`) or compiler plugin annotation resolution (`umath-lint`), verify tests against earlier JDKs using `-PtestJavaHome`:

```sh
./gradlew check -PtestJavaHome="$JDK8_HOME"
./gradlew check -PtestJavaHome="$JDK17_HOME"
./gradlew check -PtestJavaHome="$JDK21_HOME"
```

### Benchmarks

Benchmarks live in `umath/src/jmh/java` and are compiled as part of `check`:

```sh
./gradlew :umath:jmh
./gradlew :umath:jmh -PjmhInclude='U128Benchmark\..*'
```

## Commit Messages and Releases

This repository uses [Conventional Commits](https://www.conventionalcommits.org/) and automates changelogs and releases via **release-please**:

- `feat:` — New public API or capability
- `fix:` — Bug fix
- `perf:` — Performance improvement
- `refactor:` — Code restructuring without behavior change
- `test:` — Test additions or adjustments
- `docs:` — Documentation updates
- `build:` / `ci:` / `chore:` — Build system, CI, or maintenance changes

Do not manually edit version numbers in `gradle.properties` or `.release-please-manifest.json`; release-please manages them via Release PRs.

## Pull Requests

1. Keep changes focused and well-tested (add boundary cases to `BigIntegerOracleTest`, `ValueTypesTest`, `UnsignedMemoryTest`, or `UMathLintTest` as appropriate).
2. Run `./gradlew spotlessApply` and `./gradlew build` locally.
3. Update `README.md` or `AGENTS.md` if public behavior, build tasks, or invariants change.
4. Fill out the pull request template clearly and use a Conventional Commit title.
