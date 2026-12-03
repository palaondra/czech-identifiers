// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * A Czech birth number ({@code rodné číslo}) that has passed the structural rules.
 *
 * <p>Validity here does not mean the number was assigned or that the person exists.
 * Parsing is offline. A number assigned in Slovakia before 1 January 1993 is
 * accepted when it meets the same shape; the library cannot see the place of assignment.
 *
 * <h2>Shape</h2>
 *
 * <p>Surrounding whitespace is ignored. One slash may sit after the sixth digit
 * ({@code YYMMDD/SSS} or {@code YYMMDD/SSSS}). Spaces around that slash, any other
 * punctuation, and letters are rejected. The slash is a writing convention, not
 * part of Act No. 133/2000 Sb., § 13.
 *
 * <p>Nine digits are accepted only when the encoded date is before 1 January 1954.
 * They have no checksum (§ 13(4)). Ten digits must satisfy the checksum below.
 * The suffix {@code 9999} is not special: implementations that skip the checksum
 * for it are not followed, because that exception is not in the Act.
 *
 * <h2>Month, sex, supplementary series</h2>
 *
 * <ul>
 *   <li>01–12 male, 51–62 female: standard series (§ 13(3))</li>
 *   <li>21–32 male, 71–82 female: supplementary series, month plus 20 or 70 (§ 13(5))</li>
 * </ul>
 *
 * <p>The calendar day must exist, including 29 February in leap years only.
 * Supplementary series are rejected by default when the encoded date is before
 * {@link BirthNumberOptions#SUPPLEMENTARY_SERIES_EFFECTIVE_DATE}. See that class.
 *
 * <h2>Century</h2>
 *
 * <p>The statute stores only {@code YY}. The default reading, which is an
 * implementation rule, is:
 *
 * <ul>
 *   <li>Nine digits: {@code 19YY}, and the date must fall in 1900–1953.</li>
 *   <li>Ten digits, {@code YY &gt;= 54}: {@code 19YY}.</li>
 *   <li>Ten digits, {@code YY &lt;= 53}: {@code 20YY} when that date is not after
 *       the reference date, otherwise {@code 19YY}.</li>
 * </ul>
 *
 * <p>A ten-digit value may therefore resolve to a date before 1954. § 13(4) says
 * numbers assigned to people born before 1954 are nine-digit, but some holders
 * later received a ten-digit number. The specification's own vector
 * {@code 5301010000}, read on 3 December 2026, is 1953-01-01, and this class
 * accepts that reading.
 *
 * <p>From {@link BirthNumberOptions#CENTURY_COLLISION_REFERENCE} onward, a
 * ten-digit {@code YY &lt;= 53} is rejected when both centuries are real dates on
 * or before the reference date ({@link InvalidBirthNumberException.Reason#AMBIGUOUS_CENTURY}).
 * {@code YY &gt;= 54} continues to mean {@code 19YY}, which will not represent
 * births in 2054–2099. See {@link BirthNumberOptions}.
 *
 * <h2>Checksum</h2>
 *
 * <p>For ten digits the whole number must be divisible by 11, which is the same
 * condition as "the tenth digit equals the first nine digits modulo 11" when that
 * remainder is 0–9. The comparison is done iteratively. {@code Integer} is not
 * used: several legal values, including the specification vector {@code 8001010006},
 * do not fit in an unsigned 32-bit integer, so {@code Integer.parseUnsignedInt}
 * would not implement the statutory rule.
 *
 * <p>When the first nine digits leave remainder 10, no tenth digit makes the
 * number divisible by 11. The historical check digit 0 is accepted only under
 * {@link BirthNumberOptions.Remainder10Policy}. {@link #hasChecksumException()}
 * is then {@code true}. Nine-digit numbers never report that flag.
 *
 * <h2>Privacy</h2>
 *
 * <p>{@link #toString()} contains the number, the date and the encoded sex.
 * Do not log it. {@link InvalidBirthNumberException} does not contain the input.
 */
public final class BirthNumber {

    /**
     * Sex encoded by the month field of the statute. This is the administrative
     * marker in § 13, not a self-described gender.
     */
    public enum Sex {
        /** Month field 01–12 or 21–32. */
        MALE,
        /** Month field 51–62 or 71–82. */
        FEMALE
    }

    private final String digits;
    private final LocalDate birthDate;
    private final Sex sex;
    private final boolean supplementarySeries;
    private final boolean checksumException;

    private BirthNumber(
            String digits,
            LocalDate birthDate,
            Sex sex,
            boolean supplementarySeries,
            boolean checksumException) {
        this.digits = digits;
        this.birthDate = birthDate;
        this.sex = sex;
        this.supplementarySeries = supplementarySeries;
        this.checksumException = checksumException;
    }

    /**
     * Parses with {@link BirthNumberOptions#defaults()}.
     *
     * @param raw the birth number, with or without a slash
     * @return the parsed value
     * @throws InvalidBirthNumberException if {@code raw} is null, blank, or structurally invalid
     */
    public static BirthNumber parse(String raw) {
        return parse(raw, BirthNumberOptions.defaults());
    }

    /**
     * Parses with the given options.
     *
     * @param raw the birth number, with or without a slash
     * @param options century, remainder-10 and supplementary-series policy
     * @return the parsed value
     * @throws InvalidBirthNumberException if {@code raw} is null, blank, or structurally invalid
     * @throws NullPointerException if {@code options} is null
     */
    public static BirthNumber parse(String raw, BirthNumberOptions options) {
        Objects.requireNonNull(options, "options");
        String digits = normalize(raw);
        if (digits.length() != 9 && digits.length() != 10) {
            throw invalid(InvalidBirthNumberException.Reason.INVALID_LENGTH,
                    "Birth number must have 9 or 10 digits.");
        }
        MonthParts month = decodeMonth(digits);
        int yearTwoDigits = Integer.parseInt(digits.substring(0, 2));
        int day = Integer.parseInt(digits.substring(4, 6));
        LocalDate reference = options.referenceDate()
                .orElseGet(() -> LocalDate.now(BirthNumberOptions.REFERENCE_ZONE));
        LocalDate date = resolveDate(yearTwoDigits, month.calendarMonth, day, digits.length(), reference);
        if (date.isAfter(reference)) {
            throw invalid(InvalidBirthNumberException.Reason.FUTURE_DATE,
                    "Birth number encodes a date after the reference date.");
        }
        if (month.supplementary
                && !options.allowSupplementarySeriesBeforeEffectiveDate()
                && date.isBefore(BirthNumberOptions.SUPPLEMENTARY_SERIES_EFFECTIVE_DATE)) {
            throw invalid(InvalidBirthNumberException.Reason.SUPPLEMENTARY_SERIES,
                    "Supplementary month series is not accepted before its effective date.");
        }
        boolean checksumException = false;
        if (digits.length() == 10) {
            checksumException = verifyChecksum(digits, date, options.remainder10Policy());
        }
        return new BirthNumber(digits, date, month.sex, month.supplementary, checksumException);
    }

    /**
     * @param raw the birth number, with or without a slash
     * @return the value, or empty when {@link #parse(String)} would throw
     */
    public static Optional<BirthNumber> tryParse(String raw) {
        return tryParse(raw, BirthNumberOptions.defaults());
    }

    /**
     * @param raw the birth number, with or without a slash
     * @param options century, remainder-10 and supplementary-series policy
     * @return the value, or empty when {@link #parse(String, BirthNumberOptions)} would throw
     * @throws NullPointerException if {@code options} is null
     */
    public static Optional<BirthNumber> tryParse(String raw, BirthNumberOptions options) {
        try {
            return Optional.of(parse(raw, options));
        } catch (InvalidBirthNumberException ex) {
            return Optional.empty();
        }
    }

    /**
     * @param raw the birth number, with or without a slash
     * @return {@code true} when {@link #parse(String)} would succeed
     */
    public static boolean isValid(String raw) {
        return tryParse(raw).isPresent();
    }

    /**
     * @param raw the birth number, with or without a slash
     * @param options century, remainder-10 and supplementary-series policy
     * @return {@code true} when {@link #parse(String, BirthNumberOptions)} would succeed
     * @throws NullPointerException if {@code options} is null
     */
    public static boolean isValid(String raw, BirthNumberOptions options) {
        return tryParse(raw, options).isPresent();
    }

    /**
     * Nine or ten digits, with no slash.
     *
     * @return the normalised digits
     */
    public String digits() {
        return digits;
    }

    /**
     * {@code YYMMDD/SSS} or {@code YYMMDD/SSSS}.
     *
     * @return the slash form
     */
    public String formatted() {
        return digits.substring(0, 6) + "/" + digits.substring(6);
    }

    /**
     * Calendar date after the century rule.
     *
     * @return the encoded birth date
     */
    public LocalDate birthDate() {
        return birthDate;
    }

    /**
     * @return the sex encoded by the month field
     */
    public Sex sex() {
        return sex;
    }

    /**
     * @return {@code true} when the month field uses +20 or +70
     */
    public boolean isSupplementarySeries() {
        return supplementarySeries;
    }

    /**
     * @return {@code true} when the value was accepted only because the
     *     remainder-10 check digit 0 was allowed. The number is then not divisible by 11.
     */
    public boolean hasChecksumException() {
        return checksumException;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BirthNumber that)) {
            return false;
        }
        return supplementarySeries == that.supplementarySeries
                && checksumException == that.checksumException
                && digits.equals(that.digits)
                && birthDate.equals(that.birthDate)
                && sex == that.sex;
    }

    @Override
    public int hashCode() {
        return Objects.hash(digits, birthDate, sex, supplementarySeries, checksumException);
    }

    /**
     * Contains the birth number, the date and the encoded sex. Do not log it.
     */
    @Override
    public String toString() {
        return "BirthNumber{" + formatted()
                + ", " + birthDate
                + ", " + sex
                + (supplementarySeries ? ", supplementary" : "")
                + (checksumException ? ", checksumException" : "")
                + "}";
    }

    private static String normalize(String raw) {
        if (raw == null) {
            throw invalid(InvalidBirthNumberException.Reason.MISSING, "Birth number is missing.");
        }
        String stripped = raw.strip();
        if (stripped.isEmpty()) {
            throw invalid(InvalidBirthNumberException.Reason.MISSING, "Birth number is missing.");
        }
        int slash = stripped.indexOf('/');
        String digits = stripped;
        if (slash >= 0) {
            if (slash != 6 || stripped.indexOf('/', slash + 1) >= 0) {
                throw invalid(InvalidBirthNumberException.Reason.MALFORMED,
                        "Birth number contains a character that is not allowed.");
            }
            digits = stripped.substring(0, 6) + stripped.substring(7);
        }
        if (digits.isEmpty() || !Ascii.digits(digits)) {
            throw invalid(InvalidBirthNumberException.Reason.MALFORMED,
                    "Birth number contains a character that is not allowed.");
        }
        return digits;
    }

    private static MonthParts decodeMonth(String digits) {
        int field = Integer.parseInt(digits.substring(2, 4));
        if (field >= 1 && field <= 12) {
            return new MonthParts(field, Sex.MALE, false);
        }
        if (field >= 21 && field <= 32) {
            return new MonthParts(field - 20, Sex.MALE, true);
        }
        if (field >= 51 && field <= 62) {
            return new MonthParts(field - 50, Sex.FEMALE, false);
        }
        if (field >= 71 && field <= 82) {
            return new MonthParts(field - 70, Sex.FEMALE, true);
        }
        throw invalid(InvalidBirthNumberException.Reason.INVALID_DATE,
                "Birth number does not encode a real calendar date.");
    }

    private static LocalDate resolveDate(int yearTwoDigits, int month, int day, int length, LocalDate reference) {
        if (length == 9) {
            LocalDate date = calendarOrNull(1900 + yearTwoDigits, month, day);
            if (date == null) {
                throw invalid(InvalidBirthNumberException.Reason.INVALID_DATE,
                        "Birth number does not encode a real calendar date.");
            }
            if (!date.isBefore(LocalDate.of(1954, 1, 1))) {
                throw invalid(InvalidBirthNumberException.Reason.INVALID_LENGTH,
                        "A nine-digit birth number is only valid before 1 January 1954.");
            }
            return date;
        }
        if (yearTwoDigits >= 54) {
            LocalDate date = calendarOrNull(1900 + yearTwoDigits, month, day);
            if (date == null) {
                throw invalid(InvalidBirthNumberException.Reason.INVALID_DATE,
                        "Birth number does not encode a real calendar date.");
            }
            return date;
        }
        LocalDate nineteenth = calendarOrNull(1900 + yearTwoDigits, month, day);
        LocalDate twentyFirst = calendarOrNull(2000 + yearTwoDigits, month, day);
        boolean nineteenthOk = nineteenth != null && !nineteenth.isAfter(reference);
        boolean twentyFirstOk = twentyFirst != null && !twentyFirst.isAfter(reference);
        if (!reference.isBefore(BirthNumberOptions.CENTURY_COLLISION_REFERENCE)
                && nineteenthOk
                && twentyFirstOk) {
            throw invalid(InvalidBirthNumberException.Reason.AMBIGUOUS_CENTURY,
                    "Birth number century cannot be resolved without guessing.");
        }
        if (twentyFirstOk) {
            return twentyFirst;
        }
        if (nineteenthOk) {
            return nineteenth;
        }
        if (nineteenth == null && twentyFirst == null) {
            throw invalid(InvalidBirthNumberException.Reason.INVALID_DATE,
                    "Birth number does not encode a real calendar date.");
        }
        throw invalid(InvalidBirthNumberException.Reason.FUTURE_DATE,
                "Birth number encodes a date after the reference date.");
    }

    private static boolean verifyChecksum(
            String digits,
            LocalDate date,
            BirthNumberOptions.Remainder10Policy policy) {
        int remainder = mod11(digits.substring(0, 9));
        int tenth = digits.charAt(9) - '0';
        if (remainder < 10) {
            if (tenth != remainder) {
                throw invalid(InvalidBirthNumberException.Reason.CHECKSUM,
                        "Birth number checksum is not satisfied.");
            }
            return false;
        }
        boolean yearAllowed = switch (policy) {
            case ALWAYS -> true;
            case NEVER -> false;
            case UP_TO_1985 -> date.getYear() <= 1985;
        };
        if (tenth == 0 && yearAllowed) {
            return true;
        }
        throw invalid(InvalidBirthNumberException.Reason.CHECKSUM,
                "Birth number checksum is not satisfied.");
    }

    private static int mod11(String digits) {
        int remainder = 0;
        for (int i = 0; i < digits.length(); i++) {
            remainder = (remainder * 10 + (digits.charAt(i) - '0')) % 11;
        }
        return remainder;
    }

    private static LocalDate calendarOrNull(int year, int month, int day) {
        try {
            return LocalDate.of(year, month, day);
        } catch (DateTimeException ex) {
            return null;
        }
    }

    private static InvalidBirthNumberException invalid(InvalidBirthNumberException.Reason reason, String message) {
        return new InvalidBirthNumberException(reason, message);
    }

    private record MonthParts(int calendarMonth, Sex sex, boolean supplementary) {
    }
}
