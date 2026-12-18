package com.churnofages.server.churn;

import com.churnofages.rules.chapter.KamadhenuState;
import com.churnofages.server.churn.CampaignDocument.KamadhenuDoc;

/** Converts between the rules' Kamadhenu state and the stored document. */
final class KamadhenuMapper {

    private KamadhenuMapper() {
    }

    static KamadhenuState toState(KamadhenuDoc d) {
        if (d == null) {
            return KamadhenuState.NOT_RISEN;
        }
        return new KamadhenuState(d.roseAt(), d.holder() == null ? null : KamadhenuState.Holder.valueOf(d.holder()),
                d.playerWindow(), d.windowEndsAt(), d.heldSince(), d.holdEndsAt(), d.nextRivalRaidAt(),
                d.rivalRaidsLaunched(), d.rivalRaidsThisHold(), d.wonAt());
    }

    static KamadhenuDoc toDoc(KamadhenuState s) {
        return new KamadhenuDoc(s.roseAt(), s.holder() == null ? null : s.holder().name(), s.playerWindow(),
                s.windowEndsAt(), s.heldSince(), s.holdEndsAt(), s.nextRivalRaidAt(), s.rivalRaidsLaunched(),
                s.rivalRaidsThisHold(), s.wonAt());
    }
}
