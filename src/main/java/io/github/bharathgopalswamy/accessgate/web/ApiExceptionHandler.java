package io.github.bharathgopalswamy.accessgate.web;

import io.github.bharathgopalswamy.accessgate.service.ActionNotAllowedException;
import io.github.bharathgopalswamy.accessgate.service.NotFoundException;
import io.github.bharathgopalswamy.accessgate.service.RuleViolationException;
import io.github.bharathgopalswamy.accessgate.service.SodConflictException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/** Turns business errors into RFC 9457 problem responses with a readable message for the person. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Not found", e.getMessage(), List.of());
    }

    @ExceptionHandler(ActionNotAllowedException.class)
    ProblemDetail notAllowed(ActionNotAllowedException e) {
        return problem(HttpStatus.FORBIDDEN, "Not allowed", e.getMessage(), List.of());
    }

    @ExceptionHandler(RuleViolationException.class)
    ProblemDetail ruleViolation(RuleViolationException e) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "Request not valid", "Please fix the following.", e.getProblems());
    }

    @ExceptionHandler(SodConflictException.class)
    ProblemDetail sodConflict(SodConflictException e) {
        return problem(HttpStatus.CONFLICT, "Segregation of duties conflict", e.getMessage(), e.getConflicts());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalid(MethodArgumentNotValidException e) {
        List<String> problems = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).toList();
        return problem(HttpStatus.BAD_REQUEST, "Invalid input", "Some fields are missing or invalid.", problems);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail unreadable(HttpMessageNotReadableException e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid input", "The request body could not be read.", List.of());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail, List<String> problems) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, detail);
        p.setTitle(title);
        p.setProperty("problems", problems);
        return p;
    }
}
