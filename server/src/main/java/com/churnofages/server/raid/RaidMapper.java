package com.churnofages.server.raid;

import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidInput;
import com.churnofages.rules.raid.RaidResult;
import com.churnofages.rules.raid.RaidSetup;
import com.churnofages.server.churn.RivalMapper;
import com.churnofages.server.raid.RaidDocument.InputDoc;
import com.churnofages.server.raid.RaidDocument.ResultDoc;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Converts between the rules' raid records and the stored document. */
final class RaidMapper {

    private RaidMapper() {
    }

    static RaidSetup setup(RaidDocument doc) {
        return new RaidSetup(doc.getSeed(), RivalMapper.toCamp(doc.getDefender()), units(doc.getAttackers()),
                doc.getRaiderSpeedPercent(), doc.isAsuraChampion(), astra(doc.getAstra()), doc.isRaiderTree(),
                com.churnofages.server.camp.CampMapper.toForge(doc.getRaiderForge()));
    }

    static com.churnofages.rules.raid.AstraPower astra(RaidDocument.AstraDoc d) {
        return d == null ? com.churnofages.rules.raid.AstraPower.ONE
                : new com.churnofages.rules.raid.AstraPower(d.blasts(), d.rechargeTicks(), d.tapasPerExtra(),
                        Boolean.TRUE.equals(d.gem()));
    }

    static RaidDocument.AstraDoc toDoc(com.churnofages.rules.raid.AstraPower a) {
        return a == null || a.equals(com.churnofages.rules.raid.AstraPower.ONE) ? null
                : new RaidDocument.AstraDoc(a.blasts(), a.rechargeTicks(), a.tapasPerExtra(), a.gem() ? true : null);
    }

    static List<RaidInput> inputs(RaidDocument doc) {
        return doc.getInputs().stream().map(RaidMapper::toInput).toList();
    }

    static RaidInput toInput(InputDoc d) {
        return switch (d.kind()) {
            case "DROP_TROOPS" -> new RaidInput.DropTroops(d.tick(), UnitType.valueOf(d.unit()), d.count(), d.x(), d.y());
            case "DROP_CHAMPION" -> new RaidInput.DropChampion(d.tick(), d.x(), d.y());
            case "FIRE_ASTRA" -> new RaidInput.FireAstra(d.tick(), d.x(), d.y());
            case "RETREAT" -> new RaidInput.Retreat(d.tick());
            default -> throw new IllegalStateException("Unknown raid input " + d.kind());
        };
    }

    static InputDoc toDoc(RaidInput input) {
        return switch (input) {
            case RaidInput.DropTroops t -> new InputDoc("DROP_TROOPS", t.tick(), t.unit().name(), t.count(), t.x(), t.y());
            case RaidInput.DropChampion c -> new InputDoc("DROP_CHAMPION", c.tick(), null, null, c.x(), c.y());
            case RaidInput.FireAstra a -> new InputDoc("FIRE_ASTRA", a.tick(), null, null, a.x(), a.y());
            case RaidInput.Retreat r -> new InputDoc("RETREAT", r.tick(), null, null, null, null);
        };
    }

    static ResultDoc toDoc(RaidResult r) {
        return new ResultDoc(r.reason().name(), r.endTick(), r.destructionPercent(), r.sabhaDestroyed(), r.victory(),
                r.lootGrain(), r.lootTimber(), names(r.attackerLosses()), names(r.defenderLosses()), r.championFell(),
                r.lootTapas(), r.wallsBroken(), r.astraTapas() == 0 ? null : r.astraTapas(),
                r.attackerReturned().isEmpty() ? null : names(r.attackerReturned()),
                r.defenderReturned().isEmpty() ? null : names(r.defenderReturned()),
                r.lootOre() == 0 ? null : r.lootOre());
    }

    static RaidResult toResult(ResultDoc d) {
        return new RaidResult(Battle.EndReason.valueOf(d.reason()), d.endTick(), d.destructionPercent(),
                d.sabhaDestroyed(), d.victory(), d.lootGrain(), d.lootTimber(), d.lootTapas(), units(d.attackerLosses()),
                units(d.defenderLosses()), d.championFell(), d.wallsBroken() == null ? List.of() : d.wallsBroken(),
                d.astraTapasPaid(), units(d.attackerReturned()), units(d.defenderReturned()), d.lootOreTaken());
    }

    static Map<String, Integer> names(Map<UnitType, Integer> units) {
        Map<String, Integer> out = new LinkedHashMap<>();
        units.forEach((type, n) -> out.put(type.name(), n));
        return out;
    }

    static Map<UnitType, Integer> units(Map<String, Integer> names) {
        Map<UnitType, Integer> out = new EnumMap<>(UnitType.class);
        if (names != null) {
            names.forEach((name, n) -> out.put(UnitType.valueOf(name), n));
        }
        return out;
    }
}
