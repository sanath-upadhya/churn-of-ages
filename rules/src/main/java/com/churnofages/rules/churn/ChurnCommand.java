package com.churnofages.rules.churn;

import com.churnofages.rules.model.Faction;

/** A request from a player, or from the rival director, about its rope post. */
public sealed interface ChurnCommand permits ChurnCommand.StartShift, ChurnCommand.RecallWorkers {

    Faction side();

    /** Station workers at the side's rope post for one shift. Their grain is paid now. */
    record StartShift(Faction side, int workers) implements ChurnCommand {
    }

    /** Bring the workers home before the shift ends. Their grain isn't refunded. */
    record RecallWorkers(Faction side) implements ChurnCommand {
    }
}
