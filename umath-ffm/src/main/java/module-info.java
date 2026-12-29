// SPDX-License-Identifier: Apache-2.0

/** Unsigned integer I/O for foreign memory segments. */
@org.jspecify.annotations.NullMarked
module dev.gateguardian.umath.ffm {
    requires transitive dev.gateguardian.umath;
    requires static org.jspecify;

    exports dev.gateguardian.umath.ffm;
}
