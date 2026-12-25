package io.github.baakiai.baaki.common.error;

import java.util.Map;
import java.util.TreeMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every exception into the same kind of reply, and logs it at the right level. */
@RestControllerAdvice
@Slf4j
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    /** Tells the caller which fields are wrong, and why. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
        MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        e.getBindingResult().getFieldErrors()
            .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Some fields are not valid");
        problem.setProperty("errors", errors);
        return handleExceptionInternal(e, problem, headers, status, request);
    }

    @ExceptionHandler
    ResponseEntity<Object> handleNotFound(NotFoundException e, WebRequest request) {
        return refuse(e, HttpStatus.NOT_FOUND, request);
    }

    @ExceptionHandler
    ResponseEntity<Object> handleConflict(ConflictException e, WebRequest request) {
        return refuse(e, HttpStatus.CONFLICT, request);
    }

    /** Anything we didn't expect. The details go to the log, never to the caller. */
    @ExceptionHandler
    ResponseEntity<Object> handleUnexpected(Exception e, WebRequest request) {
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Something went wrong on our side");
        return handleExceptionInternal(e, problem, new HttpHeaders(), status, request);
    }

    /** Only for our own exceptions, whose messages are written for the caller. */
    private ResponseEntity<Object> refuse(RuntimeException e, HttpStatus status, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, e.getMessage());
        return handleExceptionInternal(e, problem, new HttpHeaders(), status, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
        Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String path = request.getDescription(false);
        if (status.is5xxServerError()) {
            log.error("Request failed: {}", path, e);
        } else {
            // The exception's message can repeat what the user typed, so only its type is logged
            log.debug("Request refused with {}: {} ({})", status.value(), path, e.getClass().getSimpleName());
        }
        return super.handleExceptionInternal(e, body, headers, status, request);
    }
}
