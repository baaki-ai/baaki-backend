package io.github.baakiai.baaki.common.error;

import lombok.Getter;

/** For a rule that annotations can't check, such as one that depends on another field or on today's date. */
@Getter
public class InvalidFieldException extends RuntimeException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }
}
