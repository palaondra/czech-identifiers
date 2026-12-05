// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import java.util.Objects;
import java.util.Optional;

/**
 * A Czech tax identification number ({@code DIČ}), structurally checked.
 *
 * <p>Act No. 280/2009 Sb., § 130, requires the prefix {@code CZ} and a stem that
 * is either a general identifier or an identifier assigned by the tax authority.
 * In practice the stem is an {@link Ico} (legal person), a {@link BirthNumber}
 * (natural person), or a tax-authority number. A passing check does not mean the
 * person is registered for VAT. This type does not call ADIS or VIES.
 *
 * <h2>Normalisation</h2>
 *
 * <p>Surrounding whitespace is removed. The prefix is matched without regard to
 * case and is returned as {@code CZ}. At most one ASCII space may appear between
 * the prefix and the stem. A slash inside a birth-number stem is rejected: the
 * DIČ stem is the birth number without a slash.
 *
 * <h2>Stem</h2>
 *
 * <ul>
 *   <li>Eight digits: {@link Kind#LEGAL_ENTITY}, validated as an {@link Ico}.
 *       An eight-digit stem that starts with {@code 699} is still an IČO.
 *       There is no overlap with a birth number, which has 9 or 10 digits.</li>
 *   <li>Nine or ten digits that are a birth number under the supplied
 *       {@link BirthNumberOptions}: {@link Kind#NATURAL_PERSON}.</li>
 *   <li>Otherwise, nine digits starting with {@code 699}:
 *       {@link Kind#TAX_AUTHORITY_ASSIGNED}. The Financial Administration leaflet
 *       on group VAT registration describes {@code CZ699nnnnnk} (nine-digit stem).
 *       That pattern is administrative practice, not a rule in the Tax Procedure
 *       Code or the VAT Act. The leaflet calls {@code k} a check digit and does
 *       not publish the algorithm, so none is applied. Other lengths that start
 *       with {@code 699} are rejected. Offline, a {@code 699} value is not split
 *       into "VAT group" versus "natural person without a birth number".</li>
 * </ul>
 *
 * <p>{@link #isChecksumVerified()} is {@code false} for a tax-authority stem and
 * for a birth number accepted only under the historical remainder-10 exception.
 * It is {@code true} for an IČO and for a birth number that meets the statutory
 * rule, including a nine-digit birth number, which has no check digit by § 13(4).
 *
 * <p>{@link #toString()} contains the canonical DIČ. Exception messages do not.
 */
public final class Dic {

    /**
     * Which structural case produced the stem.
     */
    public enum Kind {
        /** Stem is an eight-digit {@link Ico}. */
        LEGAL_ENTITY,
        /** Stem is a {@link BirthNumber}. */
        NATURAL_PERSON,
        /**
         * Nine-digit stem starting with {@code 699}. The final digit was not checked
         * against a published algorithm.
         */
        TAX_AUTHORITY_ASSIGNED
    }

    private final Kind kind;
    private final String stem;
    private final Ico ico;
    private final BirthNumber birthNumber;
    private final boolean checksumVerified;

    private Dic(Kind kind, String stem, Ico ico, BirthNumber birthNumber, boolean checksumVerified) {
        this.kind = kind;
        this.stem = stem;
        this.ico = ico;
        this.birthNumber = birthNumber;
        this.checksumVerified = checksumVerified;
    }

    /**
     * Parses with {@link BirthNumberOptions#defaults()} when the stem is a birth number.
     *
     * @param raw a DIČ, optionally with one space after the prefix
     * @return the parsed value
     * @throws InvalidDicException if {@code raw} is null, blank, or structurally invalid
     */
    public static Dic parse(String raw) {
        return parse(raw, BirthNumberOptions.defaults());
    }

    /**
     * Parses, using {@code options} only when the stem is checked as a birth number.
     *
     * @param raw a DIČ, optionally with one space after the prefix
     * @param options policy applied to a birth-number stem
     * @return the parsed value
     * @throws InvalidDicException if {@code raw} is null, blank, or structurally invalid
     * @throws NullPointerException if {@code options} is null
     */
    public static Dic parse(String raw, BirthNumberOptions options) {
        Objects.requireNonNull(options, "options");
        if (raw == null || raw.strip().isEmpty()) {
            throw new InvalidDicException(InvalidDicException.Reason.MISSING, "DIČ is missing.");
        }
        String stripped = raw.strip();
        if (stripped.length() < 2 || !stripped.regionMatches(true, 0, "CZ", 0, 2)) {
            throw new InvalidDicException(
                    InvalidDicException.Reason.INVALID_PREFIX, "DIČ must start with the country prefix CZ.");
        }
        String stem = stripped.substring(2);
        if (!stem.isEmpty() && stem.charAt(0) == ' ') {
            stem = stem.substring(1);
            if (!stem.isEmpty() && stem.charAt(0) == ' ') {
                throw new InvalidDicException(
                        InvalidDicException.Reason.MALFORMED,
                        "DIČ may contain at most one space after the country prefix.");
            }
        }
        if (stem.isEmpty() || !Ascii.digits(stem)) {
            throw new InvalidDicException(InvalidDicException.Reason.MALFORMED, "DIČ stem must be digits.");
        }
        if (stem.length() == 8) {
            try {
                return new Dic(Kind.LEGAL_ENTITY, stem, Ico.parse(stem), null, true);
            } catch (InvalidIcoException ex) {
                throw new InvalidDicException(
                        InvalidDicException.Reason.INVALID_STEM,
                        "DIČ stem is not a valid organisation identifier.",
                        ex);
            }
        }
        if (stem.length() == 9 || stem.length() == 10) {
            try {
                BirthNumber birthNumber = BirthNumber.parse(stem, options);
                return new Dic(
                        Kind.NATURAL_PERSON,
                        stem,
                        null,
                        birthNumber,
                        !birthNumber.hasChecksumException());
            } catch (InvalidBirthNumberException ex) {
                if (stem.length() == 9 && stem.startsWith("699")) {
                    return new Dic(Kind.TAX_AUTHORITY_ASSIGNED, stem, null, null, false);
                }
                throw new InvalidDicException(
                        InvalidDicException.Reason.INVALID_STEM,
                        "DIČ stem is not a structurally valid identifier.",
                        ex);
            }
        }
        throw new InvalidDicException(
                InvalidDicException.Reason.INVALID_STEM, "DIČ stem is not a structurally valid identifier.");
    }

    /**
     * @param raw a DIČ
     * @return the value, or empty when {@link #parse(String)} would throw
     */
    public static Optional<Dic> tryParse(String raw) {
        return tryParse(raw, BirthNumberOptions.defaults());
    }

    /**
     * @param raw a DIČ
     * @param options policy applied to a birth-number stem
     * @return the value, or empty when {@link #parse(String, BirthNumberOptions)} would throw
     * @throws NullPointerException if {@code options} is null
     */
    public static Optional<Dic> tryParse(String raw, BirthNumberOptions options) {
        try {
            return Optional.of(parse(raw, options));
        } catch (InvalidDicException ex) {
            return Optional.empty();
        }
    }

    /**
     * @param raw a DIČ
     * @return {@code true} when {@link #parse(String)} would succeed
     */
    public static boolean isValid(String raw) {
        return tryParse(raw).isPresent();
    }

    /**
     * @param raw a DIČ
     * @param options policy applied to a birth-number stem
     * @return {@code true} when {@link #parse(String, BirthNumberOptions)} would succeed
     * @throws NullPointerException if {@code options} is null
     */
    public static boolean isValid(String raw, BirthNumberOptions options) {
        return tryParse(raw, options).isPresent();
    }

    /**
     * @return which structural case matched
     */
    public Kind kind() {
        return kind;
    }

    /**
     * @return the organisation identifier when {@link #kind()} is {@link Kind#LEGAL_ENTITY}
     */
    public Optional<Ico> ico() {
        return Optional.ofNullable(ico);
    }

    /**
     * @return the birth number when {@link #kind()} is {@link Kind#NATURAL_PERSON}
     */
    public Optional<BirthNumber> birthNumber() {
        return Optional.ofNullable(birthNumber);
    }

    /**
     * Digits after the country prefix, with no slash.
     *
     * @return the stem
     */
    public String stem() {
        return stem;
    }

    /**
     * Canonical {@code CZ} plus {@link #stem()}.
     *
     * @return the canonical form
     */
    public String formatted() {
        return "CZ" + stem;
    }

    /**
     * Whether a published check was applied and passed.
     *
     * <p>{@code false} for {@link Kind#TAX_AUTHORITY_ASSIGNED} and for a natural
     * person accepted only under the remainder-10 exception. {@code true} for a
     * legal person and for every other natural person, including a nine-digit
     * birth number (the statute requires no divisibility check there).
     *
     * @return {@code false} when no published checksum was confirmed
     */
    public boolean isChecksumVerified() {
        return checksumVerified;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Dic that)) {
            return false;
        }
        return checksumVerified == that.checksumVerified
                && kind == that.kind
                && stem.equals(that.stem)
                && Objects.equals(ico, that.ico)
                && Objects.equals(birthNumber, that.birthNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, stem, ico, birthNumber, checksumVerified);
    }

    /**
     * Contains the canonical DIČ.
     */
    @Override
    public String toString() {
        return "Dic{" + formatted() + ", " + kind + "}";
    }
}
