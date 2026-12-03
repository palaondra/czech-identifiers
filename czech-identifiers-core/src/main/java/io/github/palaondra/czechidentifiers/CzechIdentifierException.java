// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

/**
 * Base type for a rejected Czech identifier.
 *
 * <p>Messages describe the rule that failed. They do not contain the rejected
 * input, and this type does not store it. The same guarantee applies to
 * {@link #toString()} and to the cause chain.
 */
public abstract class CzechIdentifierException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    CzechIdentifierException(String message) {
        super(message);
    }

    CzechIdentifierException(String message, Throwable cause) {
        super(message, cause);
    }
}
