// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

/**
 * A tax-identifier string was missing or structurally invalid.
 *
 * <p>The rejected characters are not part of the message and are not retained.
 * A cause, when present, is another identifier exception with the same guarantee.
 */
public final class InvalidDicException extends CzechIdentifierException {

    private static final long serialVersionUID = 1L;

    /**
     * Category of the failure.
     */
    public enum Reason {
        /** Null or blank input. */
        MISSING,
        /** Characters the grammar does not allow, including more than one space after the prefix. */
        MALFORMED,
        /** The value does not start with the country prefix CZ. */
        INVALID_PREFIX,
        /** The stem is not an IČO, a birth number, or the accepted nine-digit 699 form. */
        INVALID_STEM
    }

    private final Reason reason;

    InvalidDicException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    InvalidDicException(Reason reason, String message, Throwable cause) {
        super(message, cause);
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
