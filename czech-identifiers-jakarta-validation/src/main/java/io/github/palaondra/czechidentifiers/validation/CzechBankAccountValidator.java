// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validator for {@link CzechBankAccount}. The provider constructs this class;
 * applications do not call it.
 */
public final class CzechBankAccountValidator implements ConstraintValidator<CzechBankAccount, CharSequence> {

    private boolean requireKnownBankCode = true;

    @Override
    public void initialize(CzechBankAccount constraint) {
        this.requireKnownBankCode = constraint.requireKnownBankCode();
    }

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        String raw = value.toString();
        if (compact(raw).startsWith("CZ")) {
            return io.github.palaondra.czechidentifiers.CzechBankAccount.isValidIban(raw, requireKnownBankCode);
        }
        return io.github.palaondra.czechidentifiers.CzechBankAccount.isValid(raw, requireKnownBankCode);
    }

    private static String compact(String raw) {
        StringBuilder out = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (!Character.isWhitespace(c)) {
                out.append(Character.toUpperCase(c));
            }
        }
        return out.toString();
    }
}
