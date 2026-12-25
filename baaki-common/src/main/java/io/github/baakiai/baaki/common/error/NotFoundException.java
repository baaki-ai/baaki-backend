package io.github.baakiai.baaki.common.error;

/** Also used when something exists but belongs to someone else, so callers can't tell the difference. */
public class NotFoundException extends RuntimeException {

    /** The message is shown to the caller. */
    public NotFoundException(String message) {
        super(message);
    }
}
