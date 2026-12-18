package com.churnofages.server.churn;

import com.churnofages.rules.rival.Rival;
import com.churnofages.rules.rival.RivalMove;
import com.churnofages.server.camp.CampDocument;
import com.churnofages.server.camp.CampMapper;
import com.churnofages.server.churn.CampaignDocument.MoveDoc;
import com.churnofages.server.churn.CampaignDocument.RivalCampDoc;
import com.churnofages.server.churn.CampaignDocument.RivalDoc;

import java.util.List;

/** Converts between the rules' rival and the stored document. The camp goes through {@link CampMapper}. */
final class RivalMapper {

    private RivalMapper() {
    }

    static Rival toRival(RivalDoc doc) {
        RivalCampDoc c = doc.camp();
        CampDocument camp = new CampDocument();
        camp.setFaction(c.faction());
        camp.setMapWidth(c.mapWidth());
        camp.setMapHeight(c.mapHeight());
        camp.setBuilders(c.builders());
        camp.setNextBuildingNumber(c.nextBuildingNumber());
        camp.setBuildings(c.buildings());
        camp.setResources(c.resources());
        camp.setArmy(c.army());
        List<RivalMove> moves = doc.recentMoves() == null ? List.of() : doc.recentMoves().stream()
                .map(m -> new RivalMove(m.at(), m.kind(), m.building(), m.level(), m.unit(), m.count(), m.workers()))
                .toList();
        return new Rival(doc.difficulty(), doc.seed(), CampMapper.toCamp(camp), doc.nextTurnAt(), doc.turnsTaken(),
                moves);
    }

    static RivalDoc toDoc(Rival rival) {
        CampDocument camp = new CampDocument();
        CampMapper.copyInto(rival.camp(), camp);
        RivalCampDoc c = new RivalCampDoc(camp.getFaction(), camp.getMapWidth(), camp.getMapHeight(),
                camp.getBuilders(), camp.getNextBuildingNumber(), camp.getBuildings(), camp.getResources(),
                camp.getArmy());
        List<MoveDoc> moves = rival.recentMoves().stream()
                .map(m -> new MoveDoc(m.at(), m.kind(), m.building(), m.level(), m.unit(), m.count(), m.workers()))
                .toList();
        return new RivalDoc(rival.difficulty(), rival.seed(), rival.nextTurnAt(), rival.turnsTaken(), moves, c);
    }
}
