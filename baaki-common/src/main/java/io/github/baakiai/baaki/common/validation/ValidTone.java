package io.github.baakiai.baaki.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The tones a message can have. Like most checks, it allows null. */
@Pattern(regexp = "gentle|neutral|firm", message = "must be gentle, neutral or firm")
@Constraint(validatedBy = {})
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidTone {

    String message() default "must be gentle, neutral or firm";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
