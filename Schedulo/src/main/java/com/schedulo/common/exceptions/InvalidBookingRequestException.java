package com.schedulo.common.exceptions;

public class InvalidBookingRequestException extends ScheduloException {
    public InvalidBookingRequestException(String message) {
        super(message);
    }
}