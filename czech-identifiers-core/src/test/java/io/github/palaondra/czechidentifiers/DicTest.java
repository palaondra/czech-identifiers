// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.palaondra.czechidentifiers.BirthNumberOptions.Remainder10Policy;
import io.github.palaondra.czechidentifiers.Dic.Kind;
import io.github.palaondra.czechidentifiers.InvalidDicException.Reason;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class DicTest {

    private static final BirthNumberOptions SPEC = BirthNumberOptions.builder()
            .referenceDate(LocalDate.of(2026, 12, 3))
            .build();

    @Test
    void legalEntityStems() {
        Dic cnb = Dic.parse("CZ48136450");
        assertEquals(Kind.LEGAL_ENTITY, cnb.kind());
        assertEquals("48136450", cnb.stem());
        assertEquals("CZ48136450", cnb.formatted());
        assertEquals(Ico.parse("48136450"), cnb.ico().orElseThrow());
        assertTrue(cnb.birthNumber().isEmpty());
        assertTrue(cnb.isChecksumVerified());

        Dic skoda = Dic.parse("CZ00177041");
        assertEquals("00177041", skoda.ico().orElseThrow().digits());
        assertEquals(Kind.LEGAL_ENTITY, skoda.kind());
    }

    @Test
    void caseFoldingAndASingleSpace() {
        Dic folded = Dic.parse("cz48136450");
        Dic spaced = Dic.parse("  CZ 48136450  ");
        Dic canonical = Dic.parse("CZ48136450");
        assertEquals(canonical, folded);
        assertEquals(canonical, spaced);
        assertEquals("CZ48136450", folded.formatted());
        assertEquals(canonical.hashCode(), folded.hashCode());
    }

    @Test
    void naturalPersonStemsAreSyntheticBirthNumbers() {
        Dic male = Dic.parse("CZ8001010006", SPEC);
        assertEquals(Kind.NATURAL_PERSON, male.kind());
        assertEquals(LocalDate.of(1980, 1, 1), male.birthNumber().orElseThrow().birthDate());
        assertTrue(male.ico().isEmpty());
        assertTrue(male.isChecksumVerified());

        Dic female = Dic.parse("CZ8051010000", SPEC);
        assertEquals(BirthNumber.Sex.FEMALE, female.birthNumber().orElseThrow().sex());

        Dic pre1954 = Dic.parse("CZ530101001", SPEC);
        assertEquals(LocalDate.of(1953, 1, 1), pre1954.birthNumber().orElseThrow().birthDate());
        assertEquals(9, pre1954.stem().length());
        assertTrue(pre1954.isChecksumVerified());
    }

    @Test
    void taxAuthorityStemIsSyntaxOnly() {
        Dic group = Dic.parse("CZ699000011");
        assertEquals(Kind.TAX_AUTHORITY_ASSIGNED, group.kind());
        assertEquals("699000011", group.stem());
        assertEquals("CZ699000011", group.formatted());
        assertFalse(group.isChecksumVerified());
        assertTrue(group.ico().isEmpty());
        assertTrue(group.birthNumber().isEmpty());
        assertEquals(group, Dic.parse("cz 699000011"));
    }

    @Test
    void eightDigitsStartingWith699StayAnOrganisationIdentifier() {
        String stem = "69900001";
        assertEquals(8, stem.length());
        if (Ico.isValid(stem)) {
            assertEquals(Kind.LEGAL_ENTITY, Dic.parse("CZ" + stem).kind());
        } else {
            assertFalse(Dic.isValid("CZ" + stem));
            assertEquals(Reason.INVALID_STEM, rejection("CZ" + stem));
        }
        assertFalse(Dic.isValid("CZ6990000111"));
    }

    @Test
    void birthNumberPolicyIsAppliedToTheStem() {
        BirthNumberOptions never = BirthNumberOptions.builder()
                .referenceDate(LocalDate.of(2026, 12, 3))
                .remainder10Policy(Remainder10Policy.NEVER)
                .build();
        Dic accepted = Dic.parse("CZ8501010090", SPEC);
        assertEquals(Kind.NATURAL_PERSON, accepted.kind());
        assertTrue(accepted.birthNumber().orElseThrow().hasChecksumException());
        assertFalse(accepted.isChecksumVerified());
        assertEquals(Reason.INVALID_STEM, rejection("CZ8501010090", never));

        BirthNumberOptions collision = BirthNumberOptions.builder()
                .referenceDate(BirthNumberOptions.CENTURY_COLLISION_REFERENCE)
                .build();
        assertEquals(Reason.INVALID_STEM, rejection("CZ5301010000", collision));
        assertEquals(Kind.NATURAL_PERSON, Dic.parse("CZ8001010006", collision).kind());
        assertEquals(LocalDate.of(2000, 2, 29), Dic.parse("CZ0002290002", collision).birthNumber().orElseThrow().birthDate());
    }

    @ParameterizedTest
    @ValueSource(strings = {"48136450", "CZ48136451", "CZ8001010000", "SK48136450", "CZ123", "CZ800101/0006", "CZ  48136450"})
    void specificationInvalidVectors(String raw) {
        assertFalse(Dic.isValid(raw, SPEC));
        InvalidDicException ex = assertThrows(InvalidDicException.class, () -> Dic.parse(raw, SPEC));
        assertFalse(ex.getMessage().contains(raw), ex.getMessage());
        assertFalse(ex.toString().contains(raw), ex.toString());
        if (ex.getCause() != null) {
            assertFalse(ex.getCause().getMessage().contains(raw), ex.getCause().getMessage());
        }
    }

    @Test
    void invalidReasons() {
        assertEquals(Reason.INVALID_PREFIX, rejection("48136450"));
        assertEquals(Reason.INVALID_PREFIX, rejection("SK48136450"));
        assertEquals(Reason.INVALID_STEM, rejection("CZ48136451"));
        assertEquals(Reason.INVALID_STEM, rejection("CZ8001010000"));
        assertEquals(Reason.INVALID_STEM, rejection("CZ123"));
        assertEquals(Reason.MALFORMED, rejection("CZ800101/0006"));
        assertEquals(Reason.MALFORMED, rejection("CZ  48136450"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void blankIsMissing(String raw) {
        assertEquals(Reason.MISSING, rejection(raw));
        assertFalse(Dic.isValid(raw));
        assertTrue(Dic.tryParse(raw).isEmpty());
        InvalidDicException ex = assertThrows(InvalidDicException.class, () -> Dic.parse(raw));
        assertFalse(ex.getMessage().toLowerCase().contains("null"));
    }

    private static Reason rejection(String raw) {
        return rejection(raw, SPEC);
    }

    private static Reason rejection(String raw, BirthNumberOptions options) {
        return assertThrows(InvalidDicException.class, () -> Dic.parse(raw, options)).reason();
    }
}
