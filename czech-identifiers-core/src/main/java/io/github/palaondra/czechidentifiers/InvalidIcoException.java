// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

/**
 * An organisation-identifier string was missing or structurally invalid.
 *
 * <p>The rejected characters are not part of the message and are not retained.
 */
public final class InvalidIcoException extends CzechIdentifierException {

    private static final long serialVersionUID = 1L;

    /**
     * Category of the failure.
     */
    public enum Reason {
        /** Null, blank, or an empty check-digit body. */
        MISSING,
        /** A non-digit, or a check-digit body that is not 1 to 7 digits. */
        MALFORMED,
        /** Not exactly eight digits. Shorter legacy numbers must be written with leading zeros. */
        INVALID_LENGTH,
        /** The eighth digit is not the addo-modulo-11 check digit. */
        CHECKSUM
    }

    private final Reason reason;

    InvalidIcoException(Reason reason, String message) {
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
