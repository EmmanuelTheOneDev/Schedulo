package com.schedulo.common.exceptions;

public class BookingTimeSlotAlreadyTakenException extends ScheduloException {
    public BookingTimeSlotAlreadyTakenException(String message) {
        super(message);
    }
}