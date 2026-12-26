package io.github.baakiai.baaki.message;

final class Rupees {

    /** 10001950 paise becomes ₹1,00,019.50. Java's own number formats can't group digits the Indian way. */
    static String format(long paise) {
        String rupees = Long.toString(paise / 100).replaceAll("(\\d)(?=(\\d\\d)+\\d$)", "$1,");
        long rest = paise % 100;
        return "₹" + rupees + (rest == 0 ? "" : ".%02d".formatted(rest));
    }

    private Rupees() {
    }
}
