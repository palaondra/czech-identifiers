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
 * The string is a structurally valid Czech tax identifier under
 * {@link io.github.palaondra.czechidentifiers.Dic}.
 *
 * <p>Birth-number stems use the same remainder-10 and supplementary-series
 * switches as {@link BirthNumber}. The message does not include the value.
 */
@Documented
@Constraint(validatedBy = DicValidator.class)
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
public @interface Dic {

    /**
     * @return the violation message, which must not be changed to include the value
     */
    String message() default "invalid Czech tax identification number";

    /**
     * @return validation groups
     */
    Class<?>[] groups() default {};

    /**
     * @return payload
     */
    Class<? extends Payload>[] payload() default {};

    /**
     * @return remainder-10 policy applied when the stem is a birth number
     */
    BirthNumberOptions.Remainder10Policy remainder10Policy() default BirthNumberOptions.Remainder10Policy.UP_TO_1985;

    /**
     * @return {@code true} to accept a supplementary-series birth number dated before 1 April 2004
     */
    boolean allowSupplementarySeriesBeforeEffectiveDate() default false;

    /**
     * @return ISO-8601 reference date for a birth-number stem, or empty for the Prague date
     */
    String referenceDate() default "";
}
