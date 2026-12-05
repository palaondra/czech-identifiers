// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * A Czech domestic account number that has passed CNB Decree No. 169/2011 Sb.
 *
 * <p>The national form is an optional prefix of at most six digits, an account
 * number of two to ten digits, and a four-digit payment-system code:
 * {@code prefix-number/code} or {@code number/code}. Each of the prefix and the
 * number is checked on its own with the annex weights. The number must contain
 * at least two non-zero digits. Leading zeros are insignificant and are removed
 * in {@link #prefix()}, {@link #number()} and {@link #formatted()}. A prefix
 * whose value is zero is treated as omitted. The bank code keeps its leading zeros.
 *
 * <p>Weights are applied from the right to the part padded with leading zeros to
 * ten digits: {@code 6, 3, 7, 9, 10, 5, 8, 4, 2, 1}. The weighted sum must be
 * divisible by 11. A prefix uses the same table; its extra leading zeros make
 * the left-hand weights irrelevant, which is the decree's "six right-hand weights"
 * rule. The bank code is not part of that sum.
 *
 * <h2>Bank code list</h2>
 *
 * <p>By default the code must appear in {@link CzechBankCodes#bundled()}
 * (ČKPS 256, valid from 1 December 2026, in this version of the library).
 * Pass {@code requireKnownBankCode = false} to check only that the code is four
 * digits. Pass a {@link CzechBankCodes} snapshot to use a different list.
 * A listed institution in liquidation is still structurally valid.
 *
 * <h2>IBAN</h2>
 *
 * <p>{@link #parse(String)} reads the domestic form only. {@link #fromIban(String)}
 * reads a Czech IBAN: 24 characters, country {@code CZ}, ISO 7064 mod 97-10
 * remainder 1, then the same domestic checks on the decoded prefix, number and
 * bank code. Whitespace inside an IBAN is removed, which accepts the usual
 * groups of four. A mod-97 success alone is not enough; the annex checksum is
 * still required. Generic IBAN checks that skip national check digits are not a
 * substitute (the gap discussed in Apache Commons Validator VALIDATOR-498).
 *
 * <p>Domestic whitespace is allowed only around the hyphen and the slash, and at
 * the ends. The separator characters are ASCII {@code -} and {@code /}.
 *
 * <p>The Czech IBAN is {@code CZkk} plus the bank code, the prefix padded to six
 * digits and the number padded to ten digits. Check digits are
 * {@code 98 − (BBAN + "CZ00") mod 97}.
 *
 * <p>{@link #toString()} contains the account number. Exception messages do not.
 */
public final class CzechBankAccount {

    private static final int[] WEIGHTS = {6, 3, 7, 9, 10, 5, 8, 4, 2, 1};

    private final String prefix;
    private final String number;
    private final String bankCode;

    private CzechBankAccount(String prefix, String number, String bankCode) {
        this.prefix = prefix;
        this.number = number;
        this.bankCode = bankCode;
    }

    /**
     * Domestic form. Unknown bank codes are rejected.
     *
     * @param raw {@code [prefix-]number/code}, whitespace around the separators allowed
     * @return the account
     * @throws InvalidCzechBankAccountException if {@code raw} is null, blank, or structurally invalid
     */
    public static CzechBankAccount parse(String raw) {
        return parse(raw, null, true);
    }

    /**
     * Domestic form.
     *
     * @param raw {@code [prefix-]number/code}
     * @param requireKnownBankCode {@code false} to skip the ČKPS membership test
     * @return the account
     * @throws InvalidCzechBankAccountException if {@code raw} is null, blank, or structurally invalid
     */
    public static CzechBankAccount parse(String raw, boolean requireKnownBankCode) {
        return parse(raw, null, requireKnownBankCode);
    }

    /**
     * Domestic form, using {@code bankCodes} instead of the bundled snapshot.
     * The code must be a member of that snapshot.
     *
     * @param raw {@code [prefix-]number/code}
     * @param bankCodes the list to consult
     * @return the account
     * @throws InvalidCzechBankAccountException if {@code raw} is null, blank, or structurally invalid
     * @throws NullPointerException if {@code bankCodes} is null
     */
    public static CzechBankAccount parse(String raw, CzechBankCodes bankCodes) {
        Objects.requireNonNull(bankCodes, "bankCodes");
        return parse(raw, bankCodes, true);
    }

    /**
     * Three explicit components. A null or blank prefix means the prefix is omitted.
     * Unknown bank codes are rejected.
     *
     * @param prefix zero to six digits, or null
     * @param number two to ten digits
     * @param bankCode four digits
     * @return the account
     * @throws InvalidCzechBankAccountException if a component is missing or structurally invalid
     */
    public static CzechBankAccount parse(String prefix, String number, String bankCode) {
        return assemble(prefix, number, bankCode, null, true);
    }

    /**
     * @param prefix zero to six digits, or null when omitted
     * @param number two to ten digits
     * @param bankCode four digits
     * @param requireKnownBankCode {@code false} to skip the ČKPS membership test
     * @return the account
     * @throws InvalidCzechBankAccountException if a component is missing or structurally invalid
     */
    public static CzechBankAccount parse(String prefix, String number, String bankCode, boolean requireKnownBankCode) {
        return assemble(prefix, number, bankCode, null, requireKnownBankCode);
    }

    /**
     * @param prefix zero to six digits, or null when omitted
     * @param number two to ten digits
     * @param bankCode four digits
     * @param bankCodes the list to consult; the code must be a member
     * @return the account
     * @throws InvalidCzechBankAccountException if a component is missing or structurally invalid
     * @throws NullPointerException if {@code bankCodes} is null
     */
    public static CzechBankAccount parse(String prefix, String number, String bankCode, CzechBankCodes bankCodes) {
        Objects.requireNonNull(bankCodes, "bankCodes");
        return assemble(prefix, number, bankCode, bankCodes, true);
    }

    /**
     * @param raw domestic form
     * @return the account, or empty when {@link #parse(String)} would throw
     */
    public static Optional<CzechBankAccount> tryParse(String raw) {
        return tryParse(raw, null, true);
    }

    /**
     * @param raw domestic form
     * @param requireKnownBankCode {@code false} to skip the ČKPS membership test
     * @return the account, or empty when parsing would throw
     */
    public static Optional<CzechBankAccount> tryParse(String raw, boolean requireKnownBankCode) {
        return tryParse(raw, null, requireKnownBankCode);
    }

    /**
     * @param raw domestic form
     * @param bankCodes the list to consult
     * @return the account, or empty when parsing would throw
     * @throws NullPointerException if {@code bankCodes} is null
     */
    public static Optional<CzechBankAccount> tryParse(String raw, CzechBankCodes bankCodes) {
        Objects.requireNonNull(bankCodes, "bankCodes");
        return tryParse(raw, bankCodes, true);
    }

    /**
     * @param prefix zero to six digits, or null when omitted
     * @param number two to ten digits
     * @param bankCode four digits
     * @return the account, or empty when parsing would throw
     */
    public static Optional<CzechBankAccount> tryParse(String prefix, String number, String bankCode) {
        try {
            return Optional.of(parse(prefix, number, bankCode));
        } catch (InvalidCzechBankAccountException ex) {
            return Optional.empty();
        }
    }

    /**
     * @param raw domestic form
     * @return {@code true} when {@link #parse(String)} would succeed
     */
    public static boolean isValid(String raw) {
        return tryParse(raw).isPresent();
    }

    /**
     * @param raw domestic form
     * @param requireKnownBankCode {@code false} to skip the ČKPS membership test
     * @return {@code true} when parsing would succeed
     */
    public static boolean isValid(String raw, boolean requireKnownBankCode) {
        return tryParse(raw, requireKnownBankCode).isPresent();
    }

    /**
     * @param prefix zero to six digits, or null when omitted
     * @param number two to ten digits
     * @param bankCode four digits
     * @return {@code true} when {@link #parse(String, String, String)} would succeed
     */
    public static boolean isValid(String prefix, String number, String bankCode) {
        return tryParse(prefix, number, bankCode).isPresent();
    }

    /**
     * Czech IBAN. Unknown bank codes are rejected. Domestic annex checks still run.
     *
     * @param iban 24 characters, spaces allowed
     * @return the account
     * @throws InvalidCzechBankAccountException if {@code iban} is null, blank, or structurally invalid
     */
    public static CzechBankAccount fromIban(String iban) {
        return fromIban(iban, null, true);
    }

    /**
     * @param iban 24 characters, spaces allowed
     * @param requireKnownBankCode {@code false} to skip the ČKPS membership test
     * @return the account
     * @throws InvalidCzechBankAccountException if {@code iban} is null, blank, or structurally invalid
     */
    public static CzechBankAccount fromIban(String iban, boolean requireKnownBankCode) {
        return fromIban(iban, null, requireKnownBankCode);
    }

    /**
     * @param iban 24 characters, spaces allowed
     * @param bankCodes the list to consult; the code must be a member
     * @return the account
     * @throws InvalidCzechBankAccountException if {@code iban} is null, blank, or structurally invalid
     * @throws NullPointerException if {@code bankCodes} is null
     */
    public static CzechBankAccount fromIban(String iban, CzechBankCodes bankCodes) {
        Objects.requireNonNull(bankCodes, "bankCodes");
        return fromIban(iban, bankCodes, true);
    }

    /**
     * @param iban 24 characters, spaces allowed
     * @return the account, or empty when {@link #fromIban(String)} would throw
     */
    public static Optional<CzechBankAccount> tryFromIban(String iban) {
        try {
            return Optional.of(fromIban(iban));
        } catch (InvalidCzechBankAccountException ex) {
            return Optional.empty();
        }
    }

    /**
     * @param iban 24 characters, spaces allowed
     * @return {@code true} when {@link #fromIban(String)} would succeed
     */
    public static boolean isValidIban(String iban) {
        return tryFromIban(iban).isPresent();
    }

    /**
     * @param iban 24 characters, spaces allowed
     * @param requireKnownBankCode {@code false} to skip the ČKPS membership test
     * @return {@code true} when {@link #fromIban(String, boolean)} would succeed
     */
    public static boolean isValidIban(String iban, boolean requireKnownBankCode) {
        try {
            fromIban(iban, requireKnownBankCode);
            return true;
        } catch (InvalidCzechBankAccountException ex) {
            return false;
        }
    }

    /**
     * Prefix without leading zeros. Empty when the prefix was omitted or its value is zero.
     *
     * @return the prefix, possibly empty
     */
    public String prefix() {
        return prefix;
    }

    /**
     * Account number without leading zeros. At least two digits, at least two of them non-zero.
     *
     * @return the number
     */
    public String number() {
        return number;
    }

    /**
     * Four-digit payment-system code, leading zeros preserved.
     *
     * @return the bank code
     */
    public String bankCode() {
        return bankCode;
    }

    /**
     * {@code prefix-number/code}, or {@code number/code} when the prefix is omitted.
     *
     * @return the domestic form
     */
    public String formatted() {
        if (prefix.isEmpty()) {
            return number + "/" + bankCode;
        }
        return prefix + "-" + number + "/" + bankCode;
    }

    /**
     * Compact Czech IBAN, 24 characters, no spaces.
     *
     * @return the IBAN
     */
    public String toIban() {
        String bban = bankCode + leftPad(prefix, 6) + leftPad(number, 10);
        int remainder = mod97(bban + "CZ00");
        int check = 98 - remainder;
        return "CZ" + String.format(Locale.ROOT, "%02d", check) + bban;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CzechBankAccount that)) {
            return false;
        }
        return prefix.equals(that.prefix) && number.equals(that.number) && bankCode.equals(that.bankCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(prefix, number, bankCode);
    }

    /**
     * Contains the domestic account number.
     */
    @Override
    public String toString() {
        return "CzechBankAccount{" + formatted() + "}";
    }

    private static Optional<CzechBankAccount> tryParse(String raw, CzechBankCodes bankCodes, boolean requireKnown) {
        try {
            return Optional.of(parse(raw, bankCodes, requireKnown));
        } catch (InvalidCzechBankAccountException ex) {
            return Optional.empty();
        }
    }

    private static CzechBankAccount parse(String raw, CzechBankCodes bankCodes, boolean requireKnown) {
        if (raw == null || raw.strip().isEmpty()) {
            throw failure(InvalidCzechBankAccountException.Reason.MISSING, "Bank account is missing.");
        }
        String normalized = normalizeDomestic(raw);
        int slash = normalized.indexOf('/');
        if (slash <= 0 || normalized.indexOf('/', slash + 1) >= 0) {
            throw failure(InvalidCzechBankAccountException.Reason.MALFORMED,
                    "Bank account must be written as prefix-number/bankCode or number/bankCode.");
        }
        String left = normalized.substring(0, slash);
        String bank = normalized.substring(slash + 1);
        String prefix;
        String number;
        int hyphen = left.indexOf('-');
        if (hyphen < 0) {
            prefix = "";
            number = left;
        } else if (left.indexOf('-', hyphen + 1) >= 0) {
            throw failure(InvalidCzechBankAccountException.Reason.MALFORMED,
                    "Bank account must contain at most one prefix hyphen.");
        } else {
            prefix = left.substring(0, hyphen);
            number = left.substring(hyphen + 1);
            if (prefix.isEmpty()) {
                throw failure(InvalidCzechBankAccountException.Reason.MALFORMED,
                        "Account prefix must be 1 to 6 digits when the hyphen is present.");
            }
        }
        return assemble(prefix, number, bank, bankCodes, requireKnown);
    }

    private static CzechBankAccount fromIban(String iban, CzechBankCodes bankCodes, boolean requireKnown) {
        if (iban == null || iban.strip().isEmpty()) {
            throw failure(InvalidCzechBankAccountException.Reason.MISSING, "IBAN is missing.");
        }
        String compact = removeWhitespace(iban).toUpperCase(Locale.ROOT);
        if (compact.length() != 24 || !compact.startsWith("CZ")) {
            throw failure(InvalidCzechBankAccountException.Reason.MALFORMED, "Value is not a Czech IBAN.");
        }
        for (int i = 2; i < compact.length(); i++) {
            char c = compact.charAt(i);
            if (c < '0' || c > '9') {
                throw failure(InvalidCzechBankAccountException.Reason.MALFORMED,
                        "Czech IBAN check digits and BBAN must be digits.");
            }
        }
        String rearranged = compact.substring(4) + compact.substring(0, 4);
        if (mod97(rearranged) != 1) {
            throw failure(InvalidCzechBankAccountException.Reason.IBAN_CHECKSUM, "IBAN checksum is not satisfied.");
        }
        String bban = compact.substring(4);
        return assemble(bban.substring(4, 10), bban.substring(10), bban.substring(0, 4), bankCodes, requireKnown);
    }

    private static CzechBankAccount assemble(
            String prefixRaw,
            String numberRaw,
            String bankRaw,
            CzechBankCodes bankCodes,
            boolean requireKnownBankCode) {
        String prefix = prefixRaw == null ? "" : prefixRaw.strip();
        if (numberRaw == null || numberRaw.strip().isEmpty() || bankRaw == null || bankRaw.strip().isEmpty()) {
            throw failure(InvalidCzechBankAccountException.Reason.MISSING,
                    "Bank account number or bank code is missing.");
        }
        String number = numberRaw.strip();
        String bank = bankRaw.strip();
        if (!prefix.isEmpty() && (prefix.length() > 6 || !Ascii.digits(prefix))) {
            throw failure(InvalidCzechBankAccountException.Reason.MALFORMED, "Account prefix must be 1 to 6 digits.");
        }
        if (number.length() < 2 || number.length() > 10 || !Ascii.digits(number)) {
            throw failure(InvalidCzechBankAccountException.Reason.MALFORMED,
                    "Account number must have 2 to 10 digits.");
        }
        if (bank.length() != 4 || !Ascii.digits(bank)) {
            throw failure(InvalidCzechBankAccountException.Reason.MALFORMED, "Bank code must be exactly four digits.");
        }
        int nonZero = 0;
        for (int i = 0; i < number.length(); i++) {
            if (number.charAt(i) != '0') {
                nonZero++;
            }
        }
        if (nonZero < 2) {
            throw failure(InvalidCzechBankAccountException.Reason.NUMBER_NON_ZERO_DIGITS,
                    "Account number must contain at least two non-zero digits.");
        }
        if (!prefix.isEmpty() && !weightedMod11(prefix)) {
            throw failure(InvalidCzechBankAccountException.Reason.PREFIX_CHECKSUM,
                    "Account prefix checksum is not satisfied.");
        }
        if (!weightedMod11(number)) {
            throw failure(InvalidCzechBankAccountException.Reason.NUMBER_CHECKSUM,
                    "Account number checksum is not satisfied.");
        }
        if (requireKnownBankCode) {
            CzechBankCodes codes = bankCodes == null ? CzechBankCodes.bundled() : bankCodes;
            if (!codes.contains(bank)) {
                throw failure(InvalidCzechBankAccountException.Reason.UNKNOWN_BANK_CODE,
                        "Bank code is not in the supplied payment-system code list.");
            }
        }
        return new CzechBankAccount(stripZeros(prefix), stripZeros(number), bank);
    }

    private static boolean weightedMod11(String digits) {
        String padded = leftPad(digits, 10);
        int sum = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            sum += (padded.charAt(i) - '0') * WEIGHTS[i];
        }
        return sum % 11 == 0;
    }

    private static String normalizeDomestic(String raw) {
        String stripped = raw.strip();
        StringBuilder out = new StringBuilder(stripped.length());
        for (int i = 0; i < stripped.length(); i++) {
            char c = stripped.charAt(i);
            if (c == '-' || c == '/') {
                int length = out.length();
                while (length > 0 && Character.isWhitespace(out.charAt(length - 1))) {
                    out.setLength(--length);
                }
                out.append(c);
                while (i + 1 < stripped.length() && Character.isWhitespace(stripped.charAt(i + 1))) {
                    i++;
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static String removeWhitespace(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isWhitespace(value.charAt(i))) {
                out.append(value.charAt(i));
            }
        }
        return out.toString();
    }

    private static String stripZeros(String digits) {
        int i = 0;
        while (i < digits.length() && digits.charAt(i) == '0') {
            i++;
        }
        return digits.substring(i);
    }

    private static String leftPad(String digits, int width) {
        return "0".repeat(width - digits.length()) + digits;
    }

    /**
     * ISO 7064 mod 97-10 over digits and A–Z (A = 10 … Z = 35).
     */
    private static int mod97(String value) {
        int remainder = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= '0' && c <= '9') {
                remainder = (remainder * 10 + (c - '0')) % 97;
            } else if (c >= 'A' && c <= 'Z') {
                int encoded = c - 'A' + 10;
                remainder = (remainder * 10 + encoded / 10) % 97;
                remainder = (remainder * 10 + encoded % 10) % 97;
            } else {
                throw new IllegalArgumentException("IBAN checksum saw a character that is not a digit or letter.");
            }
        }
        return remainder;
    }

    private static InvalidCzechBankAccountException failure(
            InvalidCzechBankAccountException.Reason reason, String message) {
        return new InvalidCzechBankAccountException(reason, message);
    }
}
