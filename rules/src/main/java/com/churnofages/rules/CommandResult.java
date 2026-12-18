package com.churnofages.rules;

import com.churnofages.rules.event.GameEvent;
import com.churnofages.rules.model.Camp;

import java.util.List;

/** The camp after settling and applying a command, with every event in the order it happened. */
public record CommandResult(Camp camp, List<GameEvent> events) {

    public CommandResult {
        events = List.copyOf(events);
    }
}
