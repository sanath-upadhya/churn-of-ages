package com.churnofages.server.api;

import com.churnofages.rules.RuleViolation;
import com.churnofages.server.logging.LogContext;
import com.churnofages.server.logging.LogEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrors {

    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

    public record ErrorView(String code, String message) {
    }

    /** Logs a refusal the player's own command caused: normal play, but a jump in one reason points at a bug. */
    static void refused(String reason) {
        LogEvent.COMMAND_REFUSED.on(log).addKeyValue("reason", reason).log("The rules refused a command: {}", reason);
    }

    /** The rules refused the command, for example a busy builder or too little timber. */
    @ExceptionHandler(RuleViolation.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorView ruleViolation(RuleViolation e) {
        refused(e.reason().name());
        return new ErrorView(e.reason().name(), e.getMessage());
    }

    @ExceptionHandler(BadRequest.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorView badRequest(BadRequest e) {
        LogEvent.BAD_REQUEST.on(log).addKeyValue("error", LogContext.clean(e.getMessage(), 200))
                .log("A request made no sense");
        return new ErrorView("BAD_REQUEST", e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorView unreadable(HttpMessageNotReadableException e) {
        LogEvent.BAD_REQUEST.on(log).addKeyValue("error", LogContext.clean(e.getMessage(), 200))
                .log("A request body couldn't be read");
        return new ErrorView("BAD_REQUEST", "The command body couldn't be read");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorView busy(OptimisticLockingFailureException e) {
        LogEvent.SAVE_CONFLICT.on(log).addKeyValue("error", LogContext.clean(e.getMessage(), 300))
                .log("Gave up saving: other changes kept landing first");
        return new ErrorView("TRY_AGAIN", "The camp changed while your command ran. Try again.");
    }
}
