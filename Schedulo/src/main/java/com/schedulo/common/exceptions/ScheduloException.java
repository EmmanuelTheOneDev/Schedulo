package com.schedulo.common.exceptions;

public class ScheduloException extends RuntimeException{

    public ScheduloException (String message){ super(message);}

    public ScheduloException(String message, Throwable cause) {
        super(message, cause);
    }
}
