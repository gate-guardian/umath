// SPDX-License-Identifier: Apache-2.0

/** A javac plugin for detecting signed operations on {@code @Unsigned} primitives. */
module dev.gateguardian.umath.lint {
    requires transitive jdk.compiler;
    requires static org.jspecify;

    exports dev.gateguardian.umath.lint;

    provides com.sun.source.util.Plugin with
            dev.gateguardian.umath.lint.UMathLintPlugin;
}
