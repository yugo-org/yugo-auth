package project.yugo.auth.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class RequestFailedException extends RuntimeException {
    public RequestFailedException(String message) {
        super(message);
    }
}

