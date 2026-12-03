// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

/**
 * A birth-number string was missing or structurally invalid.
 *
 * <p>The rejected characters are not part of the message and are not retained.
 */
public final class InvalidBirthNumberException extends CzechIdentifierException {

    private static final long serialVersionUID = 1L;

    /**
     * Category of the failure. Useful for callers that must not inspect the
     * original text.
     */
    public enum Reason {
        /** Null or blank input. */
        MISSING,
        /** A character other than digits, or a slash that is not the single separator after the sixth digit. */
        MALFORMED,
        /** Not 9 or 10 digits, or 9 digits for a date on or after 1 January 1954. */
        INVALID_LENGTH,
        /** Month or day does not encode a real calendar date. */
        INVALID_DATE,
        /** Ten-digit checksum failed, including a remainder-10 case the active policy rejects. */
        CHECKSUM,
        /** The date selected by the century rule is after the reference date. */
        FUTURE_DATE,
        /** Supplementary month series on a date before 1 April 2004, and the option to allow it is off. */
        SUPPLEMENTARY_SERIES,
        /** Both centuries are plausible and the library refuses to guess. See {@link BirthNumberOptions}. */
        AMBIGUOUS_CENTURY
    }

    private final Reason reason;

    InvalidBirthNumberException(Reason reason, String message) {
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
