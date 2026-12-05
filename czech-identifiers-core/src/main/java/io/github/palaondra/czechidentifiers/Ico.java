// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import java.util.Optional;

/**
 * An eight-digit Czech organisation identifier ({@code IČO}).
 *
 * <p>Act No. 89/1995 Sb. defines the identifier and does not fix the length or
 * the check digit. Both come from the ČSÚ/ROS technical document
 * "Připojení AIS editorů ROS", section 2.1.5 (addo modulo 11). A passing check
 * does not mean the entity exists in ARES or ROS.
 *
 * <p>The same document says some older identifiers do not satisfy the algorithm.
 * This type still rejects them. A future allow-list is out of scope. Callers
 * must write a legacy short number with leading zeros ({@code 00177041}, not
 * {@code 177041}); those zeros are significant for the eight-character form.
 *
 * <p>The check digit of the first seven digits {@code d1..d7} is:
 *
 * <pre>
 * r = (8·d1 + 7·d2 + 6·d3 + 5·d4 + 4·d5 + 3·d6 + 2·d7) mod 11
 * check = 1 if r = 0; 0 if r = 1; otherwise 11 − r
 * </pre>
 *
 * <p>That is the same mapping as "subtract the weighted sum from the next higher
 * multiple of 11", with difference 11 mapped to 1 and difference 10 mapped to 0.
 * {@code r = 10} therefore yields check digit 1.
 *
 * <p>{@link #toString()} contains the digits. Exception messages do not.
 */
public final class Ico {

    private static final int[] WEIGHTS = {8, 7, 6, 5, 4, 3, 2};

    private final String digits;

    private Ico(String digits) {
        this.digits = digits;
    }

    /**
     * Check digit for a body of one to seven digits. Shorter bodies are padded
     * with leading zeros to seven digits. Padding a six-digit legacy body is not
     * the same operation as parsing the eight-digit form that already contains
     * its own leading zeros: {@code checkDigit("177041")} pads to {@code 0177041},
     * whereas the Škoda Auto identifier {@code 00177041} has body {@code 0017704}.
     *
     * @param first7 one to seven ASCII digits, surrounding whitespace ignored
     * @return the check digit, 0–9
     * @throws InvalidIcoException if the body is missing or not one to seven digits
     */
    public static int checkDigit(String first7) {
        if (first7 == null || first7.strip().isEmpty()) {
            throw new InvalidIcoException(InvalidIcoException.Reason.MISSING, "IČO body is missing.");
        }
        String body = first7.strip();
        if (body.length() > 7 || !Ascii.digits(body)) {
            throw new InvalidIcoException(
                    InvalidIcoException.Reason.MALFORMED, "IČO body must be one to seven digits.");
        }
        body = "0".repeat(7 - body.length()) + body;
        int sum = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            sum += (body.charAt(i) - '0') * WEIGHTS[i];
        }
        int remainder = sum % 11;
        if (remainder == 0) {
            return 1;
        }
        if (remainder == 1) {
            return 0;
        }
        return 11 - remainder;
    }

    /**
     * @param raw eight digits, surrounding whitespace ignored
     * @return the parsed identifier
     * @throws InvalidIcoException if {@code raw} is null, blank, or structurally invalid
     */
    public static Ico parse(String raw) {
        if (raw == null || raw.strip().isEmpty()) {
            throw new InvalidIcoException(InvalidIcoException.Reason.MISSING, "IČO is missing.");
        }
        String digits = raw.strip();
        if (!Ascii.digits(digits)) {
            throw new InvalidIcoException(InvalidIcoException.Reason.MALFORMED, "IČO must contain only digits.");
        }
        if (digits.length() != 8) {
            throw new InvalidIcoException(InvalidIcoException.Reason.INVALID_LENGTH, "IČO must be exactly eight digits.");
        }
        int expected = checkDigit(digits.substring(0, 7));
        int actual = digits.charAt(7) - '0';
        if (actual != expected) {
            throw new InvalidIcoException(InvalidIcoException.Reason.CHECKSUM, "IČO checksum is not satisfied.");
        }
        return new Ico(digits);
    }

    /**
     * @param raw eight digits, surrounding whitespace ignored
     * @return the identifier, or empty when {@link #parse(String)} would throw
     */
    public static Optional<Ico> tryParse(String raw) {
        try {
            return Optional.of(parse(raw));
        } catch (InvalidIcoException ex) {
            return Optional.empty();
        }
    }

    /**
     * @param raw eight digits, surrounding whitespace ignored
     * @return {@code true} when {@link #parse(String)} would succeed
     */
    public static boolean isValid(String raw) {
        return tryParse(raw).isPresent();
    }

    /**
     * Eight digits, leading zeros preserved.
     *
     * @return the identifier
     */
    public String digits() {
        return digits;
    }

    /**
     * Same as {@link #digits()}. No grouping is defined for an IČO.
     *
     * @return the eight digits
     */
    public String formatted() {
        return digits;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Ico that)) {
            return false;
        }
        return digits.equals(that.digits);
    }

    @Override
    public int hashCode() {
        return digits.hashCode();
    }

    /**
     * Contains the eight digits.
     */
    @Override
    public String toString() {
        return "Ico{" + digits + "}";
    }
}
