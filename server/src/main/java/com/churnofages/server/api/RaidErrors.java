package com.churnofages.server.api;

import com.churnofages.rules.raid.RaidViolation;
import com.churnofages.server.api.ApiErrors.ErrorView;
import com.churnofages.server.raid.DefenseService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RaidErrors {

    /** The raid rules refused the action, for example a drop away from the edge or a second astra. */
    @ExceptionHandler(RaidViolation.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorView raidViolation(RaidViolation e) {
        ApiErrors.refused(e.reason().name());
        return new ErrorView(e.reason().name(), e.getMessage());
    }

    @ExceptionHandler(DefenseService.DefenseNotFound.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorView defenseNotFound(DefenseService.DefenseNotFound e) {
        return new ErrorView("NOT_FOUND", "That raid on your camp isn't there");
    }
}
