// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers.validation;

import io.github.palaondra.czechidentifiers.BirthNumberOptions;
import jakarta.validation.ConstraintDeclarationException;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Validator for {@link BirthNumber}. The provider constructs this class;
 * applications do not call it.
 */
public final class BirthNumberValidator implements ConstraintValidator<BirthNumber, CharSequence> {

    private BirthNumberOptions options = BirthNumberOptions.defaults();

    @Override
    public void initialize(BirthNumber constraint) {
        BirthNumberOptions.Builder builder = BirthNumberOptions.builder()
                .remainder10Policy(constraint.remainder10Policy())
                .allowSupplementarySeriesBeforeEffectiveDate(
                        constraint.allowSupplementarySeriesBeforeEffectiveDate());
        String reference = constraint.referenceDate();
        if (reference != null && !reference.isEmpty()) {
            try {
                builder.referenceDate(LocalDate.parse(reference));
            } catch (DateTimeParseException ex) {
                throw new ConstraintDeclarationException(
                        "referenceDate must be an ISO-8601 calendar date.", ex);
            }
        }
        this.options = builder.build();
    }

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return io.github.palaondra.czechidentifiers.BirthNumber.isValid(value.toString(), options);
    }
}
