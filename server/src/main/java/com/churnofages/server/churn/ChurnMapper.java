package com.churnofages.server.churn;

import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.RisenTreasure;
import com.churnofages.rules.churn.Shift;
import com.churnofages.rules.churn.SidePull;
import com.churnofages.rules.model.Faction;
import com.churnofages.server.churn.CampaignDocument.ChurnDoc;
import com.churnofages.server.churn.CampaignDocument.RisenDoc;
import com.churnofages.server.churn.CampaignDocument.ShiftDoc;
import com.churnofages.server.churn.CampaignDocument.SideDoc;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Converts between the rules' churn and the stored document. */
final class ChurnMapper {

    private ChurnMapper() {
    }

    static Churn toChurn(ChurnDoc doc) {
        Map<Faction, SidePull> sides = new EnumMap<>(Faction.class);
        if (doc.sides() != null) {
            for (Faction faction : Faction.values()) {
                SideDoc side = doc.sides().get(faction.name());
                if (side != null) {
                    ShiftDoc s = side.shift();
                    Shift shift = s == null ? null : new Shift(s.workers(), s.pullPerHour(), s.startedAt(), s.endsAt());
                    sides.put(faction, new SidePull(shift, side.pullSinceLastTreasure(), side.totalPull()));
                }
            }
        }
        return new Churn(doc.progress(), doc.limit(), doc.asOf(), sides,
                doc.risen() == null ? java.util.List.of() : doc.risen().stream()
                        .map(r -> new RisenTreasure(r.treasure(), r.roseAt(), r.devaPull(), r.asuraPull(), r.firstRaid()))
                        .toList());
    }

    static ChurnDoc toDoc(Churn churn) {
        Map<String, SideDoc> sides = new LinkedHashMap<>();
        for (Faction faction : Faction.values()) {
            SidePull side = churn.side(faction);
            Shift s = side.shift();
            ShiftDoc shift = s == null ? null : new ShiftDoc(s.workers(), s.pullPerHour(), s.startedAt(), s.endsAt());
            sides.put(faction.name(), new SideDoc(shift, side.pullSinceLastTreasure(), side.totalPull()));
        }
        return new ChurnDoc(churn.progress(), churn.limit(), churn.asOf(), sides,
                churn.risen().stream()
                        .map(r -> new RisenDoc(r.treasure(), r.roseAt(), r.devaPull(), r.asuraPull(), r.firstRaid()))
                        .toList());
    }
}
