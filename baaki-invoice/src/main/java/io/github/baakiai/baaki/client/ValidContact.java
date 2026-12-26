package io.github.baakiai.baaki.client;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** An email or a phone number. Like most checks, it allows null. */
@Pattern(regexp = ValidContact.EMAIL + "|" + ValidContact.PHONE, message = "must be an email or a phone number")
@Constraint(validatedBy = {})
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@interface ValidContact {

    String EMAIL = "[^@\\s]{1,64}@[^@\\s]{1,255}";
    String PHONE = "\\+?[0-9][0-9 -]{6,18}[0-9]";

    String message() default "must be an email or a phone number";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
