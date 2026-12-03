// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers.validation;

import io.github.palaondra.czechidentifiers.BirthNumberOptions;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The string is a structurally valid Czech birth number under
 * {@link io.github.palaondra.czechidentifiers.BirthNumber}.
 *
 * <p>The message does not include the value. {@code referenceDate} is an ISO-8601
 * calendar date ({@code YYYY-MM-DD}). Leave it empty to use the current date in
 * Europe/Prague at validation time, which is the core default.
 */
@Documented
@Constraint(validatedBy = BirthNumberValidator.class)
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
public @interface BirthNumber {

    /**
     * @return the violation message, which must not be changed to include the value
     */
    String message() default "invalid Czech birth number";

    /**
     * @return validation groups
     */
    Class<?>[] groups() default {};

    /**
     * @return payload
     */
    Class<? extends Payload>[] payload() default {};

    /**
     * @return remainder-10 policy; the default matches {@link BirthNumberOptions#defaults()}
     */
    BirthNumberOptions.Remainder10Policy remainder10Policy() default BirthNumberOptions.Remainder10Policy.UP_TO_1985;

    /**
     * @return {@code true} to accept +20/+70 before 1 April 2004
     */
    boolean allowSupplementarySeriesBeforeEffectiveDate() default false;

    /**
     * @return ISO-8601 reference date, or empty for the Prague date at validation time
     */
    String referenceDate() default "";
}
