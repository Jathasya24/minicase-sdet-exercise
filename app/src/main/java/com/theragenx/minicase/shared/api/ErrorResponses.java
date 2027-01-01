package com.theragenx.minicase.shared.api;

import com.theragenx.minicase.shared.error.AccessDeniedException;
import com.theragenx.minicase.shared.error.AuthenticationException;
import com.theragenx.minicase.shared.error.FieldError;
import com.theragenx.minicase.shared.error.InvalidInputException;
import com.theragenx.minicase.shared.error.NotFoundException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** One error format for every failure: {"errors": [{"field": ..., "message": ...}]}. */
@RestControllerAdvice
class ErrorResponses {

    @ExceptionHandler(InvalidInputException.class)
    ResponseEntity<Map<String, Object>> invalid(InvalidInputException e) {
        return respond(HttpStatus.UNPROCESSABLE_ENTITY, e.errors());
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<Map<String, Object>> notFound(NotFoundException e) {
        return respond(HttpStatus.NOT_FOUND, List.of(new FieldError(null, e.getMessage())));
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<Map<String, Object>> unauthenticated(AuthenticationException e) {
        return respond(HttpStatus.UNAUTHORIZED, List.of(new FieldError(null, e.getMessage())));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Map<String, Object>> denied(AccessDeniedException e) {
        return respond(HttpStatus.FORBIDDEN, List.of(new FieldError(null, e.getMessage())));
    }

    private static ResponseEntity<Map<String, Object>> respond(HttpStatus status, List<FieldError> errors) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(Map.of("errors", errors));
    }
}
