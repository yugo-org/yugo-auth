package com.yugo.auth.exception;

import com.yugo.common.exception.ApiError;
import com.yugo.common.exception.GlobalExceptionHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AuthExceptionHandler extends GlobalExceptionHandler {

    // Auth-specific exceptions
    @ExceptionHandler({
            UserAlreadyExistsException.class,
            UnverifiedUserException.class,
            DuplicateResourceException.class,
            InvalidInputException.class,
            RequestFailedException.class,
            TokenMismatchException.class,
            ResourceNotFoundException.class
    })
    public ResponseEntity<ApiError> handleAuthExceptions(RuntimeException ex) {
        ApiError error = new ApiError();
        error.setMessage(ex.getMessage());

        if (ex instanceof UserAlreadyExistsException ||
                ex instanceof InvalidInputException ||
                ex instanceof RequestFailedException ||
                ex instanceof TokenMismatchException) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
        else if (ex instanceof UnverifiedUserException) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
        else if (ex instanceof DuplicateResourceException) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
        }
        else if (ex instanceof ResourceNotFoundException) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
        else if (ex instanceof BadCredentialsException) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
        // Handle any other specific exceptions as needed

        // Fallback to parent handler
        return super.handleCommonExceptions(ex);
    }
}