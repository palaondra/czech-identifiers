// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validator for {@link Ico}. The provider constructs this class; applications do not call it.
 */
public final class IcoValidator implements ConstraintValidator<Ico, CharSequence> {

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return io.github.palaondra.czechidentifiers.Ico.isValid(value.toString());
    }
}
