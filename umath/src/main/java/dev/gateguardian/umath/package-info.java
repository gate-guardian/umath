// SPDX-License-Identifier: Apache-2.0

/**
 * Unsigned integer arithmetic on Java primitives and immutable values.
 *
 * <p>Values from {@link dev.gateguardian.umath.U8} to {@link dev.gateguardian.umath.U128}
 * support lossless conversions such as {@link dev.gateguardian.umath.U32#toU64()}.
 * Methods starting with {@code try} return an empty optional on failure.
 * Use {@link dev.gateguardian.umath.Unsigned} for short factories.
 *
 * <p>Use {@link dev.gateguardian.umath.UMath} and {@link dev.gateguardian.umath.UnsignedArrays}
 * for raw bits. For example, {@link dev.gateguardian.umath.UMath#readU32BE(byte[], int)}
 * reads the same bits as {@link dev.gateguardian.umath.U32#readBE(byte[], int)}.
 */
@NullMarked
package dev.gateguardian.umath;

import org.jspecify.annotations.NullMarked;
