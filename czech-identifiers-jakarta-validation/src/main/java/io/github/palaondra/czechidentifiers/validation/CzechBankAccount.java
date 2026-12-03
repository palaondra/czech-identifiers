// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The string is a Czech domestic account number or a Czech IBAN.
 *
 * <p>A value whose compact form starts with {@code CZ} is read as an IBAN.
 * Anything else is read as {@code [prefix-]number/code}. Both paths use
 * {@link io.github.palaondra.czechidentifiers.CzechBankAccount}. The message
 * does not include the value.
 */
@Documented
@Constraint(validatedBy = CzechBankAccountValidator.class)
@Target({
    ElementType.METHOD,
    ElementType.FIELD,
    ElementType.ANNOTATION_TYPE,
    ElementType.CONSTRUCTOR,
    ElementType.PARAMETER,
    ElementType.TYPE_USE,
    ElementType.RECORD_COMPONENT
})
@Retention(RetentionPolicy.RUNTIME)
public @interface CzechBankAccount {

    /**
     * @return the violation message, which must not be changed to include the value
     */
    String message() default "invalid Czech bank account";

    /**
     * @return validation groups
     */
    Class<?>[] groups() default {};

    /**
     * @return payload
     */
    Class<? extends Payload>[] payload() default {};

    /**
     * @return {@code false} to accept any four-digit bank code, not only the bundled ČNB list
     */
    boolean requireKnownBankCode() default true;
}
