package com.churnofages.server.api;

import com.churnofages.rules.Rules;
import com.churnofages.rules.TrainingStatus;
import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.Shift;
import com.churnofages.rules.churn.SidePull;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.rival.Difficulty;
import com.churnofages.rules.rival.Rival;
import com.churnofages.rules.rival.RivalMove;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The JSON shapes for the rival panel. */
public final class RivalViews {

    private RivalViews() {
    }

    /**
     * GET /api/rival: the rival's camp level, army and pull on the shared meter, as of
     * {@code serverTime}. {@code recentMoves} is newest first.
     */
    public record RivalView(
            Instant serverTime,
            Difficulty difficulty,
            int campLevel,
            List<RivalBuildingView> buildings,
            RivalArmyView army,
            RivalRopeView rope,
            List<RivalMoveView> recentMoves,
            Instant nextTurnAt) {

        static RivalView of(Rival rival, Churn churn, Rules rules, Instant now) {
            Camp camp = rival.camp();
            List<RivalBuildingView> buildings = camp.buildings().stream()
                    .map(b -> RivalBuildingView.of(b, rules))
                    .toList();
            List<RivalMoveView> moves = new ArrayList<>(rival.recentMoves().stream()
                    .map(m -> RivalMoveView.of(m, rules))
                    .toList());
            Collections.reverse(moves);
            return new RivalView(now, rival.difficulty(), camp.sabha().level(), buildings,
                    RivalArmyView.of(camp, rules), RivalRopeView.of(churn, now), moves, rival.nextTurnAt());
        }
    }

    /** {@code level} is the finished level; while {@code upgradeFinishesAt} is set it is going up one. */
    public record RivalBuildingView(String id, BuildingType type, String name, int level, Instant upgradeFinishesAt) {
        static RivalBuildingView of(Building b, Rules rules) {
            return new RivalBuildingView(b.id(), b.type(), rules.catalog().spec(b.type()).name(), b.level(),
                    b.upgradeFinishesAt());
        }
    }

    /** Trained asura units by type, units still in training, and the barracks limits. */
    public record RivalArmyView(List<UnitCountView> units, int inTraining, int barracksLevel, int armySpace,
                                int armyUsed) {
        static RivalArmyView of(Camp camp, Rules rules) {
            List<UnitCountView> units = new ArrayList<>();
            Map<UnitType, Integer> queued = new EnumMap<>(UnitType.class);
            camp.army().queue().forEach(b -> queued.merge(b.type(), b.remaining(), Integer::sum));
            for (UnitType type : UnitType.values()) {
                if (type.faction() == camp.faction()) {
                    units.add(new UnitCountView(type, rules.unitCatalog().spec(type).name(), camp.army().count(type),
                            queued.getOrDefault(type, 0)));
                }
            }
            TrainingStatus status = rules.trainingStatus(camp);
            int inTraining = queued.values().stream().mapToInt(Integer::intValue).sum();
            return new RivalArmyView(units, inTraining, status.barracksLevel(), status.armySpace(), status.armyUsed());
        }
    }

    public record UnitCountView(UnitType type, String name, int trained, int inTraining) {
    }

    /**
     * The rival's pull on the shared meter next to the player's, in meter points (100 = 1%).
     * {@code workers} and {@code shiftEndsAt} are null when no asura workers are at the rope.
     */
    public record RivalRopeView(Integer workers, double pullPerHour, Instant shiftEndsAt, double totalPull,
                                double pullSinceLastTreasure, double playerTotalPull,
                                double playerPullSinceLastTreasure, double meterProgress, double meterLimit) {
        static RivalRopeView of(Churn churn, Instant now) {
            SidePull asura = churn.side(Faction.ASURA);
            SidePull deva = churn.side(Faction.DEVA);
            Shift shift = asura.shift();
            double perHour = shift != null && shift.isPullingAt(now) ? shift.pullPerHour() : 0;
            return new RivalRopeView(shift == null ? null : shift.workers(), perHour,
                    shift == null ? null : shift.endsAt(), asura.totalPull(), asura.pullSinceLastTreasure(),
                    deva.totalPull(), deva.pullSinceLastTreasure(), churn.progress(), churn.limit());
        }
    }

    /**
     * One move for the panel, with a short plain description. Fields that don't apply to the
     * kind of move are null.
     */
    public record RivalMoveView(Instant at, RivalMove.Kind kind, String text) {
        static RivalMoveView of(RivalMove m, Rules rules) {
            String text = switch (m.kind()) {
                case BUILD -> "Started building " + article(rules.catalog().spec(m.building()).name());
                case UPGRADE -> "Started raising its " + rules.catalog().spec(m.building()).name().toLowerCase()
                        + " to level " + m.level();
                case TRAIN -> "Began training " + m.count() + " "
                        + plural(rules.unitCatalog().spec(m.unit()).name().toLowerCase(), m.count());
                case ROPE_SHIFT -> "Sent " + m.workers() + " " + plural("worker", m.workers()) + " to the rope";
                case REARRANGE -> "Moved " + m.count() + " " + plural("building", m.count()) + " to make room for a ring of walls";
                case WALLS -> "Started a run of " + m.count() + " " + plural("wall", m.count()) + " in its ring";
                case RAISE_WALLS -> "Started raising " + m.count() + " " + plural("wall", m.count()) + " to level " + m.level();
                case FORGE_WEAPONS -> "Started forging weapons level " + m.level();
                case FORGE_ARMOR -> "Started forging armour level " + m.level();
            };
            return new RivalMoveView(m.at(), m.kind(), text);
        }

        private static String article(String name) {
            String lower = name.toLowerCase();
            if (lower.endsWith("s")) {
                return lower;
            }
            return ("aeiou".indexOf(lower.charAt(0)) >= 0 ? "an " : "a ") + lower;
        }

        private static String plural(String word, int n) {
            return n == 1 ? word : word + "s";
        }
    }
}
