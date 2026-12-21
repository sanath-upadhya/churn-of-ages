package com.churnofages.server.churn;

import com.churnofages.rules.model.Camp;
import com.churnofages.rules.rival.Rival;
import com.churnofages.rules.rival.RivalMove;
import com.churnofages.server.camp.CampDocument;
import com.churnofages.server.camp.CampMapper;
import com.churnofages.server.churn.CampaignDocument.MoveDoc;
import com.churnofages.server.churn.CampaignDocument.RivalCampDoc;
import com.churnofages.server.churn.CampaignDocument.RivalDoc;

import java.util.List;

/** Converts between the rules' rival and the stored document. The camp goes through {@link CampMapper}. */
public final class RivalMapper {

    private RivalMapper() {
    }

    static Rival toRival(RivalDoc doc) {
        List<RivalMove> moves = doc.recentMoves() == null ? List.of() : doc.recentMoves().stream()
                .map(m -> new RivalMove(m.at(), m.kind(), m.building(), m.level(), m.unit(), m.count(), m.workers()))
                .toList();
        return new Rival(doc.difficulty(), doc.seed(), toCamp(doc.camp()), doc.nextTurnAt(), doc.turnsTaken(),
                moves);
    }

    /** A rival's stored camp as a rules camp. Raids keep a copy of the camp they attacked in the same shape. */
    public static Camp toCamp(RivalCampDoc c) {
        CampDocument camp = new CampDocument();
        camp.setFaction(c.faction());
        camp.setMapWidth(c.mapWidth());
        camp.setMapHeight(c.mapHeight());
        camp.setBuilders(c.builders());
        camp.setNextBuildingNumber(c.nextBuildingNumber());
        camp.setBuildings(c.buildings());
        camp.setResources(c.resources());
        camp.setArmy(c.army());
        camp.setTreasures(c.treasures());
        camp.setPoisoned(c.poisoned());
        return CampMapper.toCamp(camp);
    }

    /** A rules camp in the stored shape of a rival's camp. */
    public static RivalCampDoc toCampDoc(Camp rulesCamp) {
        CampDocument camp = new CampDocument();
        CampMapper.copyInto(rulesCamp, camp);
        return new RivalCampDoc(camp.getFaction(), camp.getMapWidth(), camp.getMapHeight(),
                camp.getBuilders(), camp.getNextBuildingNumber(), camp.getBuildings(), camp.getResources(),
                camp.getArmy(), camp.getTreasures(), camp.getPoisoned());
    }

    static RivalDoc toDoc(Rival rival) {
        RivalCampDoc c = toCampDoc(rival.camp());
        List<MoveDoc> moves = rival.recentMoves().stream()
                .map(m -> new MoveDoc(m.at(), m.kind(), m.building(), m.level(), m.unit(), m.count(), m.workers()))
                .toList();
        return new RivalDoc(rival.difficulty(), rival.seed(), rival.nextTurnAt(), rival.turnsTaken(), moves, c);
    }
}
