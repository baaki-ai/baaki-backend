package io.github.baakiai.baaki.invoice;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** An invoice's amount in paise. */
@NotNull
@Positive
@Max(value = ValidAmount.MAX_PAISE, message = "must be 100 crore rupees or less")
@Constraint(validatedBy = {})
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@interface ValidAmount {

    long MAX_PAISE = 100_000_000_000L;

    String message() default "must be an amount";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
