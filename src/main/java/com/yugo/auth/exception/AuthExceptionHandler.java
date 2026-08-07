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
        log.warn("Handled auth exception: {}", ex.getMessage(), ex);

        if (ex instanceof UserAlreadyExistsException ||
                ex instanceof InvalidInputException ||
                ex instanceof InvalidTokenException ||
                ex instanceof RequestFailedException ||
                ex instanceof TokenMismatchException) {
            return respond(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        else if (ex instanceof UnverifiedUserException) {
            return respond(HttpStatus.UNAUTHORIZED, ex.getMessage());
        }
        else if (ex instanceof DuplicateResourceException) {
            return respond(HttpStatus.CONFLICT, ex.getMessage());
        }
        else if (ex instanceof ResourceNotFoundException) {
            return respond(HttpStatus.NOT_FOUND, ex.getMessage());
        }
        else if (ex instanceof BadCredentialsException) {
            return respond(HttpStatus.UNAUTHORIZED, ex.getMessage());
        }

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
        if (ex instanceof AccessDeniedException) {
            log.warn("Access denied: {}", ex.getMessage());
            return respond(HttpStatus.FORBIDDEN,
                    ex.getMessage() != null ? ex.getMessage() : "Access denied — insufficient role");
        }

        if (ex instanceof AuthenticationCredentialsNotFoundException ||
                ex instanceof BadCredentialsException ||
                ex instanceof UnauthorizedException) {
            // Routine (no/expired session, wrong password) — log the message, not a stacktrace.
            log.info("Auth 401: {}", ex.getMessage());
            return respond(HttpStatus.UNAUTHORIZED, ex.getMessage());
        }

        // Everything else (including Spring's missing-part / bad-request errors) is
        // classified and fully populated by the shared handler.
        return super.handleCommonExceptions(ex);
    }
}
