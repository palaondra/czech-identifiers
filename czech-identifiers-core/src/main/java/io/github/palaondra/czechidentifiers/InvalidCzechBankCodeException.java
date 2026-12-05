// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

/**
 * A payment-system code was missing, not four digits, or absent from the bundled list.
 *
 * <p>The rejected characters are not part of the message and are not retained.
 */
public final class InvalidCzechBankCodeException extends CzechIdentifierException {

    private static final long serialVersionUID = 1L;

    /**
     * Category of the failure.
     */
    public enum Reason {
        /** Null or blank input. */
        MISSING,
        /** Not exactly four ASCII digits. Leading zeros are significant, so {@code 800} is malformed. */
        MALFORMED,
        /** Four digits, but not present in the bundled ČNB snapshot. */
        UNKNOWN
    }

    private final Reason reason;

    InvalidCzechBankCodeException(Reason reason, String message) {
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
