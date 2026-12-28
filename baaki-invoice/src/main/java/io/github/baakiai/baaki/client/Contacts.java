package io.github.baakiai.baaki.client;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat;
import com.google.i18n.phonenumbers.Phonenumber.PhoneNumber;
import java.util.Optional;
import java.util.regex.Pattern;

/** A client's contact is an email or a phone number. */
final class Contacts {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]{1,64}@[^@\\s]{1,255}");
    // The library also finds numbers inside other text, so only let through what people type in a phone number
    private static final Pattern PHONE_CHARACTERS = Pattern.compile("[0-9+() .-]{1,30}");
    private static final String HOME_COUNTRY = "IN";
    private static final PhoneNumberUtil PHONES = PhoneNumberUtil.getInstance();

    static boolean isEmail(String contact) {
        return EMAIL.matcher(contact).matches();
    }

    /** Writes the number like +919876543210. Without a country code, it counts as Indian. Empty if it isn't valid. */
    static Optional<String> standardPhone(String contact) {
        if (!PHONE_CHARACTERS.matcher(contact).matches()) {
            return Optional.empty();
        }
        try {
            PhoneNumber number = PHONES.parse(contact, HOME_COUNTRY);
            return PHONES.isValidNumber(number)
                ? Optional.of(PHONES.format(number, PhoneNumberFormat.E164))
                : Optional.empty();
        } catch (NumberParseException e) {
            return Optional.empty();
        }
    }

    /** Phone numbers are saved in one format. Everything else stays as typed. */
    static String standardize(String contact) {
        return contact == null ? null : standardPhone(contact).orElse(contact);
    }

    private Contacts() {
    }
}
