// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.palaondra.czechidentifiers.InvalidIcoException.Reason;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class IcoTest {

    @ParameterizedTest
    @ValueSource(strings = {"47117061", "48136450", "00177041", "45274649", "45317054", "45244782", "  48136450  "})
    void specificationValidVectors(String raw) {
        Ico ico = Ico.parse(raw);
        String digits = raw.strip();
        assertEquals(digits, ico.digits());
        assertEquals(digits, ico.formatted());
        assertEquals(independentCheck(digits.substring(0, 7)), digits.charAt(7) - '0');
        assertEquals(ico, Ico.tryParse(raw).orElseThrow());
        assertTrue(Ico.isValid(raw));
    }

    @Test
    void workedExamplesCoverEveryRemainderBranch() {
        assertEquals(1, Ico.checkDigit("4711706"));
        assertEquals(1, independentDifference("4711706"));
        assertEquals(0, Ico.checkDigit("4813645"));
        assertEquals(0, independentDifference("4813645"));
        assertEquals(1, Ico.checkDigit("0017704"));
        assertEquals(1, Ico.checkDigit("0000005"));
        assertEquals(1, independentDifference("0000005"));
        assertEquals(Ico.parse("00000051").digits(), "00000051");
    }

    @Test
    void paddingAShortBodyIsNotTheEightDigitForm() {
        assertEquals(1, Ico.checkDigit("177041"));
        assertEquals(1, Ico.checkDigit("0017704"));
        assertTrue(Ico.isValid("01770411"));
        assertNotEquals(Ico.parse("01770411"), Ico.parse("00177041"));
        InvalidIcoException ex = assertThrows(InvalidIcoException.class, () -> Ico.parse("177041"));
        assertEquals(Reason.INVALID_LENGTH, ex.reason());
        assertSecretHidden(ex, "177041");
    }

    @ParameterizedTest
    @ValueSource(strings = {"48136451", "47117060", "0017704", "481364501", "4813645A"})
    void specificationInvalidVectors(String raw) {
        assertFalse(Ico.isValid(raw));
        assertTrue(Ico.tryParse(raw).isEmpty());
        InvalidIcoException ex = assertThrows(InvalidIcoException.class, () -> Ico.parse(raw));
        assertSecretHidden(ex, raw);
    }

    @Test
    void invalidReasons() {
        assertEquals(Reason.CHECKSUM, assertThrows(InvalidIcoException.class, () -> Ico.parse("48136451")).reason());
        assertEquals(Reason.CHECKSUM, assertThrows(InvalidIcoException.class, () -> Ico.parse("47117060")).reason());
        assertEquals(Reason.INVALID_LENGTH, assertThrows(InvalidIcoException.class, () -> Ico.parse("0017704")).reason());
        assertEquals(Reason.INVALID_LENGTH, assertThrows(InvalidIcoException.class, () -> Ico.parse("481364501")).reason());
        assertEquals(Reason.MALFORMED, assertThrows(InvalidIcoException.class, () -> Ico.parse("4813645A")).reason());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void blankIsMissing(String raw) {
        InvalidIcoException ex = assertThrows(InvalidIcoException.class, () -> Ico.parse(raw));
        assertEquals(Reason.MISSING, ex.reason());
        assertFalse(ex.getMessage().toLowerCase().contains("null"));
        assertFalse(Ico.isValid(raw));
    }

    @Test
    void checkDigitRejectsABadBody() {
        assertEquals(Reason.MALFORMED, assertThrows(InvalidIcoException.class, () -> Ico.checkDigit("12345678")).reason());
        assertEquals(Reason.MALFORMED, assertThrows(InvalidIcoException.class, () -> Ico.checkDigit("12A")).reason());
        assertEquals(Reason.MISSING, assertThrows(InvalidIcoException.class, () -> Ico.checkDigit("  ")).reason());
        assertEquals(Reason.MISSING, assertThrows(InvalidIcoException.class, () -> Ico.checkDigit(null)).reason());
    }

    @Test
    void equalsAndHashCodeUseTheDigits() {
        Ico a = Ico.parse("00177041");
        Ico b = Ico.parse("00177041");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals("Ico{00177041}", a.toString());
    }

    private static int independentCheck(String body7) {
        return independentDifference(body7);
    }

    /** Difference to the next higher multiple of 11, with 11 mapped to 1 and 10 mapped to 0. */
    private static int independentDifference(String body) {
        String padded = "0".repeat(7 - body.length()) + body;
        int[] weights = {8, 7, 6, 5, 4, 3, 2};
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            sum += (padded.charAt(i) - '0') * weights[i];
        }
        int difference = sum % 11 == 0 ? 11 : 11 - (sum % 11);
        if (difference == 11) {
            return 1;
        }
        if (difference == 10) {
            return 0;
        }
        return difference;
    }

    private static void assertSecretHidden(Throwable ex, String secret) {
        assertFalse(ex.getMessage().contains(secret), ex.getMessage());
        assertFalse(ex.toString().contains(secret), ex.toString());
    }
}
