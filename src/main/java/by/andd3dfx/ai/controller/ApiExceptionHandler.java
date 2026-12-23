package by.andd3dfx.ai.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> handleValidationError(MethodArgumentNotValidException exception) {
        var detail = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("Invalid request");
        log.warn("Request validation failed: {}", detail);
        return problem(HttpStatus.BAD_REQUEST, detail);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ProblemDetail> handleUnreadableBody(HttpMessageNotReadableException exception) {
        log.warn("Malformed request body: {}", exception.getMostSpecificCause().getMessage());
        return problem(HttpStatus.BAD_REQUEST, "Request body is missing or malformed");
    }

    @ExceptionHandler({TransientAiException.class, ResourceAccessException.class})
    ResponseEntity<ProblemDetail> handleTransientAiFailure(RuntimeException exception) {
        log.warn("AI service is temporarily unavailable: {}", exception.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "AI service is temporarily unavailable");
    }

    @ExceptionHandler(NonTransientAiException.class)
    ResponseEntity<ProblemDetail> handleNonTransientAiFailure(NonTransientAiException exception) {
        log.warn("AI service rejected the request: {}", exception.getMessage());
        return problem(HttpStatus.BAD_GATEWAY, "AI service returned an error");
    }

    @ExceptionHandler(RestClientException.class)
    ResponseEntity<ProblemDetail> handleClientFailure(RestClientException exception) {
        log.warn("AI service request failed: {}", exception.getMessage());
        return problem(HttpStatus.BAD_GATEWAY, "AI service returned an error");
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(ProblemDetail.forStatusAndDetail(status, detail));
    }
}
