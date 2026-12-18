package com.churnofages.server.api;

import com.churnofages.rules.RuleViolation;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrors {

    public record ErrorView(String code, String message) {
    }

    /** The rules refused the command, for example a busy builder or too little timber. */
    @ExceptionHandler(RuleViolation.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorView ruleViolation(RuleViolation e) {
        return new ErrorView(e.reason().name(), e.getMessage());
    }

    @ExceptionHandler(BadRequest.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorView badRequest(BadRequest e) {
        return new ErrorView("BAD_REQUEST", e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorView unreadable(HttpMessageNotReadableException e) {
        return new ErrorView("BAD_REQUEST", "The command body couldn't be read");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorView busy(OptimisticLockingFailureException e) {
        return new ErrorView("TRY_AGAIN", "The camp changed while your command ran. Try again.");
    }
}
