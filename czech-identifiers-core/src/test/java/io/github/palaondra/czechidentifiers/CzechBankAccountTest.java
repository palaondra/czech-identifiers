// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.palaondra.czechidentifiers.InvalidCzechBankAccountException.Reason;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CzechBankAccountTest {

    @Test
    void specificationDomesticVectorsAndIbans() {
        CzechBankAccount withPrefix = CzechBankAccount.parse("19-2000145399/0800");
        assertEquals("19", withPrefix.prefix());
        assertEquals("2000145399", withPrefix.number());
        assertEquals("0800", withPrefix.bankCode());
        assertEquals("19-2000145399/0800", withPrefix.formatted());
        assertEquals("CZ6508000000192000145399", withPrefix.toIban());
        assertEquals(1, ibanMod97(withPrefix.toIban()));

        CzechBankAccount noPrefix = CzechBankAccount.parse("2000145399/0800");
        assertEquals("", noPrefix.prefix());
        assertEquals("CZ7908000000002000145399", noPrefix.toIban());
        assertEquals(1, ibanMod97(noPrefix.toIban()));

        CzechBankAccount spaced = CzechBankAccount.parse("19 - 2000145399 / 0800");
        assertEquals(withPrefix, spaced);
        assertEquals(withPrefix, CzechBankAccount.parse("\t19-2000145399/0800\n"));

        CzechBankAccount shortNumber = CzechBankAccount.parse("123/0800");
        assertEquals("123", shortNumber.number());
        assertEquals("", shortNumber.prefix());
        String shortIban = shortNumber.toIban();
        assertEquals(24, shortIban.length());
        assertTrue(shortIban.startsWith("CZ"));
        assertEquals("08000000000000000123", shortIban.substring(4));
        assertEquals(1, ibanMod97(shortIban));
    }

    @Test
    void ibanRoundTripAndGrouping() {
        CzechBankAccount account = CzechBankAccount.parse("19-2000145399/0800");
        assertEquals(account, CzechBankAccount.fromIban(account.toIban()));
        assertEquals(account, CzechBankAccount.fromIban("CZ65 0800 0000 1920 0014 5399"));
        assertEquals(account, CzechBankAccount.fromIban("cz6508000000192000145399"));
        assertTrue(CzechBankAccount.isValidIban("CZ65 0800 0000 1920 0014 5399"));
        assertEquals(account, CzechBankAccount.parse("19", "2000145399", "0800"));
        assertEquals(account, CzechBankAccount.parse("000019", "2000145399", "0800"));
        assertEquals(account, CzechBankAccount.parse(account.formatted()));
    }

    @Test
    void leadingZerosAreInsignificantExceptInTheBankCode() {
        assertEquals(CzechBankAccount.parse("123/0800"), CzechBankAccount.parse("0000000123/0800"));
        assertEquals(CzechBankAccount.parse("123/0800"), CzechBankAccount.parse("0-123/0800"));
        assertEquals(CzechBankAccount.parse("123/0800"), CzechBankAccount.parse("000000-123/0800"));
        assertEquals(CzechBankAccount.parse("19-2000145399/0800"), CzechBankAccount.parse("000019", "2000145399", " 0800 "));
        assertEquals("", CzechBankAccount.parse(null, "123", "0800").prefix());
    }

    @Test
    void bankCodeIsNotPartOfTheAnnexSum() {
        CzechBankAccount sporitelna = CzechBankAccount.parse("19-2000145399/0800");
        CzechBankAccount komercni = CzechBankAccount.parse("19-2000145399/0100");
        assertEquals(sporitelna.number(), komercni.number());
        assertEquals("0100", komercni.bankCode());
        assertEquals(1, ibanMod97(komercni.toIban()));
        CzechBankAccount sberbank = CzechBankAccount.parse("19-2000145399/6800");
        assertEquals("6800", sberbank.bankCode());
        assertEquals(1, ibanMod97(sberbank.toIban()));
    }

    @Test
    void unknownBankCodeIsInvalidUnlessFormatOnly() {
        assertEquals(Reason.UNKNOWN_BANK_CODE, rejection("19-2000145399/9999"));
        CzechBankAccount formatOnly = CzechBankAccount.parse("19-2000145399/9999", false);
        assertEquals("9999", formatOnly.bankCode());
        assertEquals(1, ibanMod97(formatOnly.toIban()));
        assertTrue(CzechBankAccount.isValid("19-2000145399/9999", false));
        assertFalse(CzechBankAccount.isValid("19-2000145399/9999"));
        assertTrue(CzechBankAccount.isValidIban(formatOnly.toIban(), false));
        assertFalse(CzechBankAccount.isValidIban(formatOnly.toIban()));
    }

    @Test
    void callerCanSupplyACodeList() {
        String csv = "Kód;Název;BIC;CERTIS\n9999;Test institution;;-\n";
        CzechBankCodes custom = CzechBankCodes.load(
                new java.io.ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)),
                new CzechBankCodes.Metadata("test", LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 3), "n/a", "test"));
        CzechBankAccount account = CzechBankAccount.parse("19-2000145399/9999", custom);
        assertEquals("9999", account.bankCode());
        assertEquals(Reason.UNKNOWN_BANK_CODE, assertThrows(
                InvalidCzechBankAccountException.class,
                () -> CzechBankAccount.parse("19-2000145399/0800", custom)).reason());
        assertEquals(account, CzechBankAccount.fromIban(account.toIban(), custom));
    }

    @Test
    void mod97SuccessDoesNotSkipTheAnnex() {
        String bban = "0800" + "000019" + "2000145398";
        int remainder = ibanMod97Digits(bban + "CZ00");
        String iban = "CZ" + String.format("%02d", 98 - remainder) + bban;
        assertEquals(1, ibanMod97(iban));
        InvalidCzechBankAccountException ex = assertThrows(InvalidCzechBankAccountException.class,
                () -> CzechBankAccount.fromIban(iban));
        assertEquals(Reason.NUMBER_CHECKSUM, ex.reason());
        assertSecretHidden(ex, iban);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "12/0800",
        "10/0800",
        "1/0800",
        "00/0800",
        "38-2000145399/0800",
        "19-2000145398/0800",
        "19-2000145399",
        "19-2000145399/080",
        "CZ0008000000192000145399",
        "CZ6508000000192000145398",
        "DE89370400440532013000"
    })
    void specificationInvalidVectors(String raw) {
        boolean iban = raw.regionMatches(true, 0, "CZ", 0, 2) || raw.startsWith("DE");
        InvalidCzechBankAccountException ex = iban
                ? assertThrows(InvalidCzechBankAccountException.class, () -> CzechBankAccount.fromIban(raw))
                : assertThrows(InvalidCzechBankAccountException.class, () -> CzechBankAccount.parse(raw));
        assertFalse(iban ? CzechBankAccount.isValidIban(raw) : CzechBankAccount.isValid(raw));
        assertSecretHidden(ex, raw.replace(" ", ""));
    }

    @Test
    void invalidReasons() {
        assertEquals(Reason.NUMBER_CHECKSUM, rejection("12/0800"));
        assertEquals(Reason.NUMBER_NON_ZERO_DIGITS, rejection("10/0800"));
        assertEquals(Reason.NUMBER_NON_ZERO_DIGITS, rejection("00/0800"));
        assertEquals(Reason.MALFORMED, rejection("1/0800"));
        assertEquals(Reason.PREFIX_CHECKSUM, rejection("38-2000145399/0800"));
        assertEquals(Reason.NUMBER_CHECKSUM, rejection("19-2000145398/0800"));
        assertEquals(Reason.MALFORMED, rejection("19-2000145399"));
        assertEquals(Reason.MALFORMED, rejection("-123/0800"));
        assertEquals(Reason.MALFORMED, rejection("19-2000 145399/0800"));
        assertEquals(Reason.IBAN_CHECKSUM, assertThrows(
                InvalidCzechBankAccountException.class,
                () -> CzechBankAccount.fromIban("CZ0008000000192000145399")).reason());
        assertEquals(Reason.MALFORMED, assertThrows(
                InvalidCzechBankAccountException.class,
                () -> CzechBankAccount.fromIban("DE89370400440532013000")).reason());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void blankIsMissing(String raw) {
        InvalidCzechBankAccountException ex = assertThrows(InvalidCzechBankAccountException.class, () -> CzechBankAccount.parse(raw));
        assertEquals(Reason.MISSING, ex.reason());
        assertFalse(ex.getMessage().toLowerCase().contains("null"));
        assertFalse(CzechBankAccount.isValid(raw));
        assertTrue(CzechBankAccount.tryParse(raw).isEmpty());
        assertFalse(CzechBankAccount.isValidIban(raw));
        assertTrue(CzechBankAccount.tryFromIban(raw).isEmpty());
    }

    @Test
    void threeArgumentValidation() {
        assertTrue(CzechBankAccount.isValid("19", "2000145399", "0800"));
        assertTrue(CzechBankAccount.tryParse(null, "123", "0800").isPresent());
        assertFalse(CzechBankAccount.isValid("38", "2000145399", "0800"));
        assertFalse(CzechBankAccount.isValid("19", "10", "0800"));
        assertFalse(CzechBankAccount.isValid("19", null, "0800"));
        assertEquals(Reason.MISSING, assertThrows(
                InvalidCzechBankAccountException.class,
                () -> CzechBankAccount.parse("19", null, "0800")).reason());
    }

    private static Reason rejection(String raw) {
        return assertThrows(InvalidCzechBankAccountException.class, () -> CzechBankAccount.parse(raw)).reason();
    }

    private static void assertSecretHidden(Throwable ex, String secret) {
        assertFalse(ex.getMessage().contains(secret), ex.getMessage());
        assertFalse(ex.toString().contains(secret), ex.toString());
    }

    /** Independent ISO 7064 check: letters expanded, then BigInteger mod 97. */
    static int ibanMod97(String iban) {
        String compact = iban.replace(" ", "");
        return ibanMod97Digits(compact.substring(4) + compact.substring(0, 4));
    }

    private static int ibanMod97Digits(String rearranged) {
        StringBuilder digits = new StringBuilder(rearranged.length() + 4);
        for (int i = 0; i < rearranged.length(); i++) {
            char c = rearranged.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            } else {
                digits.append(c - 'A' + 10);
            }
        }
        return new BigInteger(digits.toString()).mod(BigInteger.valueOf(97)).intValue();
    }
}
