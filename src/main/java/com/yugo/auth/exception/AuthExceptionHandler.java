package com.yugo.auth.exception;

import com.yugo.common.exception.ApiError;
import com.yugo.common.exception.GlobalExceptionHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class AuthExceptionHandler extends GlobalExceptionHandler {

    // Auth-specific exceptions
    @ExceptionHandler({
            UserAlreadyExistsException.class,
            UnverifiedUserException.class,
            DuplicateResourceException.class,
            InvalidInputException.class,
            InvalidTokenException.class,
            RequestFailedException.class,
            TokenMismatchException.class,
            ResourceNotFoundException.class
    })
    public ResponseEntity<ApiError> handleAuthExceptions(RuntimeException ex) {
        ApiError error = new ApiError();
        error.setMessage(ex.getMessage());
        log.warn("Handled auth exception: {}", ex.getMessage(), ex);

        if (ex instanceof UserAlreadyExistsException ||
                ex instanceof InvalidInputException ||
                ex instanceof InvalidTokenException ||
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

    @Override
    @ExceptionHandler({
            com.yugo.common.exception.InvalidTokenException.class,
            UnauthorizedException.class,
            BadCredentialsException.class,
            com.yugo.common.exception.ApiException.class,
            Exception.class
    })
    public ResponseEntity<ApiError> handleCommonExceptions(Exception ex) {
        ApiError error = new ApiError();
        error.setMessage(ex.getMessage());

        if (ex instanceof AccessDeniedException) {
            log.warn("Access denied: {}", ex.getMessage());
            error.setMessage(ex.getMessage() != null ? ex.getMessage() : "Access denied — insufficient role");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }

        if (ex instanceof AuthenticationCredentialsNotFoundException ||
                ex instanceof BadCredentialsException ||
                ex instanceof UnauthorizedException) {
            log.warn("Handled authentication exception: {}", ex.getMessage(), ex);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }

        if (ex instanceof IllegalArgumentException) {
            log.warn("Handled invalid request: {}", ex.getMessage(), ex);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }

        log.error("Unhandled exception in yugo-auth", ex);
        return super.handleCommonExceptions(ex);
    }
}
