package com.schedulo.common.exceptions;

/** Raised when the configured AI provider is unreachable or returns an unusable reply. */
public class AiServiceException extends ScheduloException {
    public AiServiceException(String message) {
        super(message);
    }

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
