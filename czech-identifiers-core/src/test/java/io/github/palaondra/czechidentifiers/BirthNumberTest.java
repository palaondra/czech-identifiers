// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.palaondra.czechidentifiers.BirthNumber.Sex;
import io.github.palaondra.czechidentifiers.BirthNumberOptions.Remainder10Policy;
import io.github.palaondra.czechidentifiers.InvalidBirthNumberException.Reason;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.Month;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class BirthNumberTest {

    private static final LocalDate SPEC_DAY = LocalDate.of(2026, 12, 3);

    /** Reference date used by the specification vectors gathered on 3 December 2026. */
    private static final BirthNumberOptions SPEC = BirthNumberOptions.builder()
            .referenceDate(SPEC_DAY)
            .build();

    @ParameterizedTest
    @CsvSource({
        "8001010006, MALE, 1980-01-01, false, false",
        "800101/0006, MALE, 1980-01-01, false, false",
        "'  800101/0006  ', MALE, 1980-01-01, false, false",
        "8051010000, FEMALE, 1980-01-01, false, false",
        "805101/0000, FEMALE, 1980-01-01, false, false",
        "0424010004, MALE, 2004-04-01, true, false",
        "0425010003, MALE, 2004-05-01, true, false",
        "0475010008, FEMALE, 2004-05-01, true, false",
        "0521010006, MALE, 2005-01-01, true, false",
        "0571010000, FEMALE, 2005-01-01, true, false",
        "0451010010, FEMALE, 2004-01-01, false, false",
        "0002290002, MALE, 2000-02-29, false, false",
        "530101001, MALE, 1953-01-01, false, false",
        "530101/001, MALE, 1953-01-01, false, false",
        "535101001, FEMALE, 1953-01-01, false, false",
        "5401010010, MALE, 1954-01-01, false, false",
        "8501010090, MALE, 1985-01-01, false, true",
        "5301010000, MALE, 1953-01-01, false, false"
    })
    void specificationValidVectors(String raw, Sex sex, String date, boolean supplementary, boolean checksumException) {
        BirthNumber parsed = BirthNumber.parse(raw, SPEC);
        assertEquals(sex, parsed.sex());
        assertEquals(LocalDate.parse(date), parsed.birthDate());
        assertEquals(supplementary, parsed.isSupplementarySeries());
        assertEquals(checksumException, parsed.hasChecksumException());
        assertEquals(raw.strip().replace("/", ""), parsed.digits());
        assertEquals(parsed.digits().substring(0, 6) + "/" + parsed.digits().substring(6), parsed.formatted());
        assertTrue(BirthNumber.isValid(raw, SPEC));
        assertEquals(parsed, BirthNumber.tryParse(raw, SPEC).orElseThrow());
        if (parsed.digits().length() == 10 && !checksumException) {
            assertEquals(0, new BigInteger(parsed.digits()).mod(BigInteger.valueOf(11)).intValue());
        }
        if (checksumException) {
            assertEquals(1, new BigInteger(parsed.digits()).mod(BigInteger.valueOf(11)).intValue());
        }
    }

    @Test
    void specificationVectorDoesNotFitInUnsigned32Bits() {
        assertTrue(Long.parseLong("8001010006") > 0xFFFF_FFFFL);
        assertEquals(0, new BigInteger("8001010006").mod(BigInteger.valueOf(11)).intValue());
    }

    @ParameterizedTest
    @CsvSource({
        "8001010000, CHECKSUM",
        "8002300009, INVALID_DATE",
        "8013010005, INVALID_DATE",
        "540101001, INVALID_LENGTH",
        "000229001, INVALID_DATE",
        "0421010007, SUPPLEMENTARY_SERIES",
        "0471010001, SUPPLEMENTARY_SERIES",
        "9921010000, SUPPLEMENTARY_SERIES",
        "8601010100, CHECKSUM",
        "800101000, INVALID_LENGTH",
        "80010100066, INVALID_LENGTH",
        "'80 01 01 0006', MALFORMED",
        "abcdefghij, MALFORMED",
        "800101/00/06, MALFORMED",
        "80010/10006, MALFORMED",
        "800101/, INVALID_LENGTH"
    })
    void specificationInvalidVectors(String raw, Reason reason) {
        InvalidBirthNumberException ex = assertThrows(InvalidBirthNumberException.class, () -> BirthNumber.parse(raw, SPEC));
        assertEquals(reason, ex.reason());
        assertFalse(BirthNumber.isValid(raw, SPEC));
        assertTrue(BirthNumber.tryParse(raw, SPEC).isEmpty());
        assertSecretHidden(ex, raw.strip());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "   "})
    void blankIsMissing(String raw) {
        InvalidBirthNumberException ex = assertThrows(InvalidBirthNumberException.class, () -> BirthNumber.parse(raw, SPEC));
        assertEquals(Reason.MISSING, ex.reason());
        assertFalse(BirthNumber.isValid(raw));
        assertTrue(BirthNumber.tryParse(raw).isEmpty());
        assertFalse(ex.getMessage().toLowerCase().contains("null"));
        assertFalse(ex.toString().toLowerCase().contains("null"));
    }

    @Test
    void slashAndWhitespaceDoNotChangeEquality() {
        BirthNumber a = BirthNumber.parse("800101/0006", SPEC);
        BirthNumber b = BirthNumber.parse("  8001010006\n", SPEC);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals("800101/0006", a.formatted());
        assertNotEquals(a, "8001010006");
        assertNotEquals(null, a);
    }

    @Test
    void remainder10Policies() {
        String in1985 = "8501010090";
        String in1986 = "8601010100";
        assertTrue(BirthNumber.parse(in1985, SPEC).hasChecksumException());

        BirthNumberOptions never = BirthNumberOptions.builder()
                .referenceDate(SPEC_DAY)
                .remainder10Policy(Remainder10Policy.NEVER)
                .build();
        assertEquals(Reason.CHECKSUM, rejection(in1985, never));
        assertEquals(Reason.CHECKSUM, rejection(in1986, never));

        BirthNumberOptions always = BirthNumberOptions.builder()
                .referenceDate(SPEC_DAY)
                .remainder10Policy(Remainder10Policy.ALWAYS)
                .build();
        BirthNumber later = BirthNumber.parse(in1986, always);
        assertEquals(LocalDate.of(1986, 1, 1), later.birthDate());
        assertTrue(later.hasChecksumException());

        assertEquals(Reason.CHECKSUM, rejection("8501010091", always));
        assertEquals(Reason.CHECKSUM, rejection("8501010091", SPEC));
    }

    @Test
    void remainder10BoundaryIsTheEncodedYear() {
        String december1985 = remainder10(1985, 12, 31);
        String january1986 = remainder10(1986, 1, 1);
        assertTrue(BirthNumber.parse(december1985, SPEC).hasChecksumException());
        assertEquals(LocalDate.of(1985, 12, 31), BirthNumber.parse(december1985, SPEC).birthDate());
        assertEquals(Reason.CHECKSUM, rejection(january1986, SPEC));
    }

    @Test
    void supplementarySeriesCanBeAllowedBeforeTheEffectiveDate() {
        BirthNumberOptions lenient = BirthNumberOptions.builder()
                .referenceDate(SPEC_DAY)
                .allowSupplementarySeriesBeforeEffectiveDate(true)
                .build();
        BirthNumber male = BirthNumber.parse("0421010007", lenient);
        assertEquals(LocalDate.of(2004, 1, 1), male.birthDate());
        assertEquals(Sex.MALE, male.sex());
        assertTrue(male.isSupplementarySeries());

        BirthNumber female = BirthNumber.parse("0471010001", lenient);
        assertEquals(LocalDate.of(2004, 1, 1), female.birthDate());
        assertEquals(Sex.FEMALE, female.sex());

        BirthNumber in1999 = BirthNumber.parse("9921010000", lenient);
        assertEquals(LocalDate.of(1999, 1, 1), in1999.birthDate());
        assertTrue(in1999.isSupplementarySeries());

        BirthNumber nineDigit = BirthNumber.parse("532101001", lenient);
        assertEquals(LocalDate.of(1953, 1, 1), nineDigit.birthDate());
        assertTrue(nineDigit.isSupplementarySeries());
        assertFalse(nineDigit.hasChecksumException());
        assertEquals(Reason.SUPPLEMENTARY_SERIES, rejection("532101001", SPEC));
    }

    @Test
    void supplementarySeriesStartsOn1April2004() {
        assertEquals(LocalDate.of(2004, 4, 1), BirthNumber.parse("0424010004", SPEC).birthDate());
        String dayBefore = tenDigit(2004, 23, 31);
        assertEquals(Reason.SUPPLEMENTARY_SERIES, rejection(dayBefore, SPEC));
        BirthNumberOptions lenient = BirthNumberOptions.builder()
                .referenceDate(SPEC_DAY)
                .allowSupplementarySeriesBeforeEffectiveDate(true)
                .build();
        assertEquals(LocalDate.of(2004, 3, 31), BirthNumber.parse(dayBefore, lenient).birthDate());
    }

    @ParameterizedTest
    @MethodSource("monthBoundaries")
    void monthFieldBoundaries(int year, int monthField, Sex sex, Month month, boolean supplementary) {
        String raw = tenDigit(year, monthField, 15);
        BirthNumber parsed = BirthNumber.parse(raw, SPEC);
        assertEquals(sex, parsed.sex());
        assertEquals(LocalDate.of(year, month.getValue(), 15), parsed.birthDate());
        assertEquals(month, parsed.birthDate().getMonth());
        assertEquals(supplementary, parsed.isSupplementarySeries());
    }

    static Stream<Arguments> monthBoundaries() {
        return Stream.of(
                Arguments.of(1980, 1, Sex.MALE, Month.JANUARY, false),
                Arguments.of(1980, 12, Sex.MALE, Month.DECEMBER, false),
                Arguments.of(2005, 21, Sex.MALE, Month.JANUARY, true),
                Arguments.of(2005, 32, Sex.MALE, Month.DECEMBER, true),
                Arguments.of(1980, 51, Sex.FEMALE, Month.JANUARY, false),
                Arguments.of(1980, 62, Sex.FEMALE, Month.DECEMBER, false),
                Arguments.of(2005, 71, Sex.FEMALE, Month.JANUARY, true),
                Arguments.of(2005, 82, Sex.FEMALE, Month.DECEMBER, true));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 13, 20, 33, 50, 63, 70, 83, 99})
    void impossibleMonthFieldsAreRejected(int monthField) {
        String nine = String.format("80%02d15000", monthField);
        int remainder = mod11(nine);
        String raw = nine + (remainder == 10 ? 0 : remainder);
        assertEquals(Reason.INVALID_DATE, rejection(raw, SPEC));
    }

    @Test
    void leapYears() {
        assertEquals(LocalDate.of(2000, 2, 29), BirthNumber.parse("0002290002", SPEC).birthDate());
        assertEquals(Reason.INVALID_DATE, rejection("000229001", SPEC));
        assertEquals(LocalDate.of(1996, 2, 29), BirthNumber.parse(tenDigit(1996, 2, 29), SPEC).birthDate());
        assertEquals(Reason.INVALID_DATE, rejection(tenDigitIgnoringDate(1999, 2, 29), SPEC));
        assertEquals(LocalDate.of(2004, 2, 29), BirthNumber.parse(tenDigit(2004, 2, 29), SPEC).birthDate());
        assertEquals(LocalDate.of(1953, 2, 28), BirthNumber.parse("530228000", SPEC).birthDate());
        assertEquals(Reason.INVALID_DATE, rejection("530229000", SPEC));
    }

    @Test
    void dayLimits() {
        assertEquals(LocalDate.of(1980, 1, 31), BirthNumber.parse(tenDigit(1980, 1, 31), SPEC).birthDate());
        assertEquals(Reason.INVALID_DATE, rejection(tenDigitIgnoringDate(1980, 4, 31), SPEC));
        assertEquals(Reason.INVALID_DATE, rejection(tenDigitIgnoringDate(1980, 1, 0), SPEC));
        assertEquals(Reason.INVALID_DATE, rejection(tenDigitIgnoringDate(1980, 1, 32), SPEC));
    }

    @Test
    void futureReferenceDateRejectsAResolvedFutureBirth() {
        BirthNumberOptions in1979 = BirthNumberOptions.builder()
                .referenceDate(LocalDate.of(1979, 12, 31))
                .build();
        assertEquals(Reason.FUTURE_DATE, rejection("8001010006", in1979));
        BirthNumberOptions onTheDay = BirthNumberOptions.builder()
                .referenceDate(LocalDate.of(1980, 1, 1))
                .build();
        assertEquals(LocalDate.of(1980, 1, 1), BirthNumber.parse("8001010006", onTheDay).birthDate());
    }

    @Test
    void centuryHeuristicPrefers20yyUntilItWouldBeInTheFuture() {
        assertEquals(LocalDate.of(1953, 1, 1), BirthNumber.parse("5301010000", SPEC).birthDate());
        BirthNumberOptions in2053 = BirthNumberOptions.builder()
                .referenceDate(LocalDate.of(2053, 6, 1))
                .build();
        assertEquals(LocalDate.of(2053, 1, 1), BirthNumber.parse("5301010000", in2053).birthDate());

        String todayIn2004 = tenDigit(2004, 6, 15);
        BirthNumberOptions beforeThatDay = BirthNumberOptions.builder()
                .referenceDate(LocalDate.of(2004, 6, 14))
                .build();
        assertEquals(LocalDate.of(1904, 6, 15), BirthNumber.parse(todayIn2004, beforeThatDay).birthDate());
        assertEquals(LocalDate.of(2004, 6, 15), BirthNumber.parse(todayIn2004, SPEC).birthDate());
    }

    @Test
    void centuryCollisionRefusesToGuessFrom2054() {
        String colliding = "5301010000";
        BirthNumberOptions onTheCliff = BirthNumberOptions.builder()
                .referenceDate(BirthNumberOptions.CENTURY_COLLISION_REFERENCE)
                .build();
        assertEquals(Reason.AMBIGUOUS_CENTURY, rejection(colliding, onTheCliff));

        String year00 = tenDigit(2000, 1, 1);
        assertEquals(LocalDate.of(2000, 1, 1), BirthNumber.parse(year00, SPEC).birthDate());
        assertEquals(Reason.AMBIGUOUS_CENTURY, rejection(year00, onTheCliff));

        assertEquals(LocalDate.of(2000, 2, 29), BirthNumber.parse("0002290002", onTheCliff).birthDate());
        assertEquals(LocalDate.of(1980, 1, 1), BirthNumber.parse("8001010006", onTheCliff).birthDate());

        BirthNumberOptions lastDayOfHeuristic = BirthNumberOptions.builder()
                .referenceDate(LocalDate.of(2053, 12, 31))
                .build();
        assertEquals(LocalDate.of(2053, 1, 1), BirthNumber.parse(colliding, lastDayOfHeuristic).birthDate());
    }

    @Test
    void suffix9999IsNotExemptFromTheChecksum() {
        String valid = null;
        for (int year = 1954; year <= 1999 && valid == null; year++) {
            String nine = String.format("%02d0101%03d", year % 100, 999);
            if (mod11(nine) == 9) {
                valid = nine + "9";
            }
        }
        assertTrue(valid != null && valid.endsWith("9999"));
        BirthNumber parsed = BirthNumber.parse(valid, SPEC);
        assertFalse(parsed.hasChecksumException());
        assertTrue(parsed.digits().endsWith("9999"));

        char[] broken = valid.toCharArray();
        broken[0] = broken[0] == '8' ? '7' : '8';
        String invalid = new String(broken);
        assertTrue(invalid.endsWith("9999"));
        assertEquals(Reason.CHECKSUM, rejection(invalid, SPEC));
    }

    @Test
    void defaultsFollowPragueToday() {
        LocalDate today = LocalDate.now(BirthNumberOptions.REFERENCE_ZONE);
        assumeTrue(today.isBefore(BirthNumberOptions.CENTURY_COLLISION_REFERENCE));
        assumeTrue(today.getYear() >= 2001 && today.getYear() <= 2053);
        LocalDate sample = today.getMonth() == Month.FEBRUARY && today.getDayOfMonth() == 29
                ? today.minusDays(1)
                : today;
        String raw = tenDigit(sample.getYear(), sample.getMonthValue(), sample.getDayOfMonth());
        assertEquals(sample, BirthNumber.parse(raw).birthDate());
        BirthNumberOptions yesterday = BirthNumberOptions.builder()
                .referenceDate(sample.minusDays(1))
                .build();
        assertEquals(sample.minusYears(100), BirthNumber.parse(raw, yesterday).birthDate());
        assertTrue(BirthNumberOptions.defaults().referenceDate().isEmpty());
    }

    @Test
    void nullOptionsAreRejected() {
        assertThrows(NullPointerException.class, () -> BirthNumber.parse("8001010006", null));
        assertThrows(NullPointerException.class, () -> BirthNumber.isValid("8001010006", null));
    }

    private static Reason rejection(String raw, BirthNumberOptions options) {
        return assertThrows(InvalidBirthNumberException.class, () -> BirthNumber.parse(raw, options)).reason();
    }

    private static void assertSecretHidden(Throwable ex, String secret) {
        assertFalse(ex.getMessage().contains(secret), ex.getMessage());
        assertFalse(ex.toString().contains(secret), ex.toString());
        if (ex.getCause() != null) {
            assertSecretHidden(ex.getCause(), secret);
        }
    }

    private static String tenDigit(int year, int monthField, int day) {
        return tenDigitIgnoringDate(year, monthField, day);
    }

    private static String tenDigitIgnoringDate(int year, int monthField, int day) {
        for (int suffix = 0; suffix <= 999; suffix++) {
            String nine = String.format("%02d%02d%02d%03d", year % 100, monthField, day, suffix);
            int remainder = mod11(nine);
            if (remainder < 10) {
                return nine + remainder;
            }
        }
        throw new IllegalStateException("no statutory check digit");
    }

    private static String remainder10(int year, int monthField, int day) {
        for (int suffix = 0; suffix <= 999; suffix++) {
            String nine = String.format("%02d%02d%02d%03d", year % 100, monthField, day, suffix);
            if (mod11(nine) == 10) {
                return nine + "0";
            }
        }
        throw new IllegalStateException("no remainder-10 body");
    }

    private static int mod11(String digits) {
        int remainder = 0;
        for (int i = 0; i < digits.length(); i++) {
            remainder = (remainder * 10 + (digits.charAt(i) - '0')) % 11;
        }
        return remainder;
    }
}
