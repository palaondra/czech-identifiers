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
 * The string is a structurally valid Czech organisation identifier under
 * {@link io.github.palaondra.czechidentifiers.Ico}.
 *
 * <p>The message does not include the value.
 */
@Documented
@Constraint(validatedBy = IcoValidator.class)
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
public @interface Ico {

    /**
     * @return the violation message, which must not be changed to include the value
     */
    String message() default "invalid Czech organisation identifier";

    /**
     * @return validation groups
     */
    Class<?>[] groups() default {};

    /**
     * @return payload
     */
    Class<? extends Payload>[] payload() default {};
}
