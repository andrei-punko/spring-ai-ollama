package by.andd3dfx.ai.controller;

import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

final class ApiProblems {

    private ApiProblems() {
    }

    static ProblemDetail forAiFailure(Throwable exception) {
        if (exception instanceof TransientAiException || exception instanceof ResourceAccessException) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "AI service is temporarily unavailable");
        }
        if (exception instanceof NonTransientAiException || exception instanceof RestClientException) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "AI service returned an error");
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error while generating response");
    }
}
