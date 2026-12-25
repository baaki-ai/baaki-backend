package io.github.baakiai.baaki.common.error;

/** The request makes sense, but not with what is already saved. */
public class ConflictException extends RuntimeException {

    /** The message is shown to the caller. */
    public ConflictException(String message) {
        super(message);
    }
}
