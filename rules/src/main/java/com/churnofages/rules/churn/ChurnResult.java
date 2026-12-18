package com.churnofages.rules.churn;

import com.churnofages.rules.model.Camp;

import java.util.List;

/**
 * The churn after settling or a command, the side's camp (changed only when a command
 * spends grain; null when the rules didn't need it), and every event in order.
 */
public record ChurnResult(Churn churn, Camp camp, List<ChurnEvent> events) {

    public ChurnResult {
        events = List.copyOf(events);
    }
}
