// SPDX-License-Identifier: Apache-2.0
/**
 * Jakarta Bean Validation constraints for Czech identifiers.
 *
 * <p>Null is valid, following Bean Validation. Pair a constraint with
 * {@code @NotNull} when a value is required. Empty text is invalid.
 *
 * <p>Violation messages do not contain the rejected value. The Bean Validation
 * API still exposes that value through {@code ConstraintViolation.getInvalidValue()};
 * do not log it for a birth number.
 *
 * <p>The only third-party dependency of this module is {@code jakarta.validation-api},
 * with {@code provided} scope. A runtime provider such as Hibernate Validator is
 * supplied by the application.
 */
package io.github.palaondra.czechidentifiers.validation;
