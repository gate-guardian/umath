// SPDX-License-Identifier: Apache-2.0

/**
 * Unsigned integer arithmetic on Java primitives and immutable values.
 *
 * <p>Values from {@link dev.gateguardian.umath.U8} to {@link dev.gateguardian.umath.U128}
 * support lossless conversions such as {@link dev.gateguardian.umath.U32#toU64()}.
 * Use {@link dev.gateguardian.umath.UInts} for short factories.
 *
 * <p>{@code add}, {@code sub} and {@code mul} wrap at the operand width.
 * For example, {@code U32.MAX.add(U32.ONE)} returns {@code U32.ZERO}.
 * Use {@code addExact} to throw on overflow or {@code addSaturated} to clamp the result.
 * Methods starting with {@code try} return an empty optional on failure.
 *
 * <p>Use {@link dev.gateguardian.umath.UMath} and {@link dev.gateguardian.umath.UArrays}
 * for raw bits. Mark primitive values with {@link dev.gateguardian.umath.Unsigned @Unsigned}
 * to enable checks by {@code umath-lint}.
 * For example, {@link dev.gateguardian.umath.UMath#readU32BE(byte[], int)}
 * reads the same bits as {@link dev.gateguardian.umath.U32#readBE(byte[], int)}.
 */
@NullMarked
package dev.gateguardian.umath;

import org.jspecify.annotations.NullMarked;
