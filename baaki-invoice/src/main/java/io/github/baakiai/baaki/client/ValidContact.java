package io.github.baakiai.baaki.client;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** An email or a complete phone number. Like most checks, it allows null. */
@Constraint(validatedBy = ValidContact.Validator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@interface ValidContact {

    String message() default "must be an email or a complete phone number, with a country code if it isn't Indian";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidContact, String> {

        @Override
        public boolean isValid(String contact, ConstraintValidatorContext context) {
            return contact == null || Contacts.isEmail(contact) || Contacts.standardPhone(contact).isPresent();
        }
    }
}
