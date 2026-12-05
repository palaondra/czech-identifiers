// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.palaondra.czechidentifiers.BirthNumberOptions;
import jakarta.validation.ConstraintDeclarationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ValidationConstraintTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void validBeanPasses() {
        Sample sample = new Sample();
        sample.birthNumber = "800101/0006";
        sample.ico = "48136450";
        sample.dic = "cz 8001010006";
        sample.account = "19 - 2000145399 / 0800";
        sample.iban = "CZ65 0800 0000 1920 0014 5399";
        assertTrue(validator.validate(sample).isEmpty());
    }

    @Test
    void nullFieldsAreValidAndBlankFieldsAreNot() {
        Sample sample = new Sample();
        assertTrue(validator.validate(sample).isEmpty());
        sample.birthNumber = "";
        sample.ico = " ";
        sample.dic = "";
        sample.account = "";
        assertEquals(4, validator.validate(sample).size());
    }

    @Test
    void violationMessagesDoNotContainTheValue() {
        Sample sample = new Sample();
        sample.birthNumber = "8001010000";
        sample.ico = "48136451";
        sample.dic = "CZ8001010000";
        sample.account = "19-2000145399/9999";
        sample.iban = "DE89370400440532013000";
        Set<ConstraintViolation<Sample>> violations = validator.validate(sample);
        assertEquals(5, violations.size());
        for (ConstraintViolation<Sample> violation : violations) {
            String invalid = String.valueOf(violation.getInvalidValue());
            assertFalse(violation.getMessage().contains(invalid), violation.getMessage());
            assertFalse(violation.getMessageTemplate().contains("validatedValue"));
        }
    }

    @Test
    void birthNumberPolicyAttributesAreHonoured() {
        StrictBirth strict = new StrictBirth();
        strict.value = "8501010090";
        assertEquals(1, validator.validate(strict).size());

        DefaultBirth defaults = new DefaultBirth();
        defaults.value = "8501010090";
        assertTrue(validator.validate(defaults).isEmpty());

        DatedBirth dated = new DatedBirth();
        dated.value = "8001010006";
        assertEquals(1, validator.validate(dated).size());
        dated.value = "5401010010";
        assertTrue(validator.validate(dated).isEmpty());
    }

    @Test
    void dicUsesTheBirthNumberPolicy() {
        StrictDic strict = new StrictDic();
        strict.value = "CZ8501010090";
        assertEquals(1, validator.validate(strict).size());
        strict.value = "CZ699000011";
        assertTrue(validator.validate(strict).isEmpty());
    }

    @Test
    void formatOnlyBankCodeCanBeSelected() {
        FormatOnlyAccount account = new FormatOnlyAccount();
        account.value = "19-2000145399/9999";
        assertTrue(validator.validate(account).isEmpty());
        Sample known = new Sample();
        known.account = "19-2000145399/9999";
        assertEquals(1, validator.validate(known).size());
    }

    @Test
    void malformedReferenceDateIsAMappingError() {
        BrokenDate broken = new BrokenDate();
        broken.value = "8001010006";
        assertThrows(ConstraintDeclarationException.class, () -> validator.validate(broken));
    }

    private static final class Sample {
        @BirthNumber
        public String birthNumber;
        @Ico
        public String ico;
        @Dic
        public String dic;
        @CzechBankAccount
        public String account;
        @CzechBankAccount
        public String iban;
    }

    private static final class DefaultBirth {
        @BirthNumber
        public String value;
    }

    private static final class StrictBirth {
        @BirthNumber(remainder10Policy = BirthNumberOptions.Remainder10Policy.NEVER)
        public String value;
    }

    private static final class DatedBirth {
        @BirthNumber(referenceDate = "1979-12-31")
        public String value;
    }

    private static final class StrictDic {
        @Dic(remainder10Policy = BirthNumberOptions.Remainder10Policy.NEVER)
        public String value;
    }

    private static final class FormatOnlyAccount {
        @CzechBankAccount(requireKnownBankCode = false)
        public String value;
    }

    private static final class BrokenDate {
        @BirthNumber(referenceDate = "not-a-date")
        public String value;
    }
}
