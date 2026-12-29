// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks integer bits as unsigned for tools such as {@code umath-lint}.
 *
 * <p>In {@code @Unsigned byte[]}, the annotation applies to the elements.
 * On a method it describes the returned bits. The declaration target also makes
 * the annotation visible to javac versions that omit type annotations when
 * reading a compiled method.
 */
@Documented
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.TYPE_USE, ElementType.METHOD})
public @interface Unsigned {}
