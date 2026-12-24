package com.schedulo.common.exceptions;

import com.schedulo.common.utils.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ExistingUserException.class)
    public ResponseEntity<ApiResponse> handleExistingUserException(ExistingUserException exception){
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body( new ApiResponse(false, exception.getMessage()));
    }

    @ExceptionHandler(IncorrectPasswordException.class)
    public ResponseEntity<ApiResponse> handleIncorrectPasswordException(IncorrectPasswordException exception){
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body( new ApiResponse( false, exception.getMessage() ));
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiResponse> handleUserNotFoundException(UserNotFoundException exception){
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body( new ApiResponse( false, exception.getMessage()));
    }

    @ExceptionHandler(BookingTimeSlotAlreadyTakenException.class)
    public ResponseEntity<ApiResponse> handleBookingTimeSlotAlreadyTakenException(
            BookingTimeSlotAlreadyTakenException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiResponse(false, exception.getMessage()));
    }

    @ExceptionHandler(InvalidBookingRequestException.class)
    public ResponseEntity<ApiResponse> handleInvalidBookingRequestException(InvalidBookingRequestException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse(false, exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("Invalid request");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse(false, message));
    }

    // ADDED for the provider dashboard: a missing provider profile returns 404 instead of 500.
    @ExceptionHandler(ProviderDoesNotExistException.class)
    public ResponseEntity<ApiResponse> handleProviderDoesNotExistException(ProviderDoesNotExistException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(false, exception.getMessage()));
    }

    // ADDED for the provider dashboard: an unknown user id returns 400 instead of 500.
    @ExceptionHandler(InvalidUserException.class)
    public ResponseEntity<ApiResponse> handleInvalidUserException(InvalidUserException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse(false, exception.getMessage()));
    }

    // ADDED for the AI intake module: model/provider failures surface as 502 instead of 500.
    @ExceptionHandler(AiServiceException.class)
    public ResponseEntity<ApiResponse> handleAiServiceException(AiServiceException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ApiResponse(false, exception.getMessage()));
    }
}
