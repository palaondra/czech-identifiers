// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

/**
 * A domestic account number or Czech IBAN was missing or structurally invalid.
 *
 * <p>The rejected characters are not part of the message and are not retained.
 */
public final class InvalidCzechBankAccountException extends CzechIdentifierException {

    private static final long serialVersionUID = 1L;

    /**
     * Category of the failure.
     */
    public enum Reason {
        /** Null or blank input, or a missing component in the three-argument form. */
        MISSING,
        /** The text is not a domestic {@code [prefix-]number/code} or a 24-character CZ IBAN. */
        MALFORMED,
        /** The prefix failed the annex weights. */
        PREFIX_CHECKSUM,
        /** The account number failed the annex weights. */
        NUMBER_CHECKSUM,
        /** The account number does not contain at least two non-zero digits. */
        NUMBER_NON_ZERO_DIGITS,
        /** ISO 7064 mod 97 did not leave remainder 1. */
        IBAN_CHECKSUM,
        /** The bank code is four digits but is not in the list that was consulted. */
        UNKNOWN_BANK_CODE
    }

    private final Reason reason;

    InvalidCzechBankAccountException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    /**
     * Why the value was rejected.
     *
     * @return the failure category
     */
    public Reason reason() {
        return reason;
    }
}
