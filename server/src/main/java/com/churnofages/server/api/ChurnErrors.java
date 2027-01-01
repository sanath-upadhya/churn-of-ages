package com.churnofages.server.api;

import com.churnofages.rules.churn.ChurnViolation;
import com.churnofages.server.api.ApiErrors.ErrorView;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ChurnErrors {

    /** The churn rules refused the command, for example a busy rope post or too little grain. */
    @ExceptionHandler(ChurnViolation.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorView churnViolation(ChurnViolation e) {
        ApiErrors.refused(e.reason().name());
        return new ErrorView(e.reason().name(), e.getMessage());
    }
}
