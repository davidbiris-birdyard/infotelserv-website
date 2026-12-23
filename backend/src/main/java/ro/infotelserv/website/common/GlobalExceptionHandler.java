package ro.infotelserv.website.common;

import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import ro.infotelserv.website.quote.TurnstileUnavailableException;
import ro.infotelserv.website.quote.TurnstileFailedException;
import ro.infotelserv.website.quote.RateLimitExceededException;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.jspecify.annotations.Nullable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
        MethodArgumentNotValidException ex,
        HttpHeaders headers,
        HttpStatusCode status,
        WebRequest request)
        {
            record FieldViolation(String field, String message) {}

            ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, "Validation failed");

            problemDetail.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> new FieldViolation(fieldError.getField(), fieldError.getDefaultMessage()))
                .toList());
            
            return ResponseEntity.of(problemDetail).build();
        }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex)
    {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
        logger.error("Unhandled exception", ex);
        return problemDetail;
    }

    @ExceptionHandler(TurnstileUnavailableException.class)
    public ProblemDetail handleTurnstileUnavailable(TurnstileUnavailableException ex)
    {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Verification is temporarily unavailable, please try again");
        return problemDetail;
    }

    @ExceptionHandler(TurnstileFailedException.class)
    public ProblemDetail handleTurnstileFailed(TurnstileFailedException ex)
    {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Verification failed, please retry the check");
        return problemDetail;
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleRateLimitExceeded(RateLimitExceededException ex)
    {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, "Too many requests, please try again later");
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds())).body(problemDetail);
    }
}