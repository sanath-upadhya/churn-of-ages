package com.churnofages.rules.rival;

import com.churnofages.rules.CommandResult;
import com.churnofages.rules.RuleViolation;
import com.churnofages.rules.Rules;
import com.churnofages.rules.TrainingStatus;
import com.churnofages.rules.catalog.BuildingSpec;
import com.churnofages.rules.catalog.UnitSpec;
import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.ChurnCatalog;
import com.churnofages.rules.churn.ChurnCommand.StartShift;
import com.churnofages.rules.churn.ChurnEvent;
import com.churnofages.rules.churn.ChurnResult;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.churn.ChurnViolation;
import com.churnofages.rules.churn.Shift;
import com.churnofages.rules.command.Command;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.command.TrainUnits;
import com.churnofages.rules.command.UpgradeBuilding;
import com.churnofages.rules.event.GameEvent;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Cost;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.UnitType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Decides one rival turn: what the asura side builds, trains and sends to the rope. A plain
 * rule-based director, as the design doc describes:
 * <ol>
 *   <li><b>Rope:</b> when its rope post is idle, it sends enough workers to pull about as hard
 *       as the player is pulling right now ({@link RivalPacing#pullMatch()}), and at least
 *       {@link RivalPacing#minWorkers()} so the meter moves even if the player stalls. Once it is
 *       more than {@link RivalPacing#leadCap()} points ahead in total pull, it drops back to the
 *       minimum.</li>
 *   <li><b>Build:</b> it works through its scripted build order, one step at a time, whenever
 *       its builder is free and it can pay while keeping {@link RivalPacing#grainReserve()}.</li>
 *   <li><b>Train:</b> it keeps its army filled to {@link RivalPacing#armyFillShare()} of its
 *       space, mixing in daitya slingers once its barracks unlocks them, and night raiders from
 *       its stable ({@link RivalPacing#raiderShare()}).</li>
 *   <li><b>Sprint:</b> close to the chapter's treasure ({@link RivalPacing#sprintWindow()}) it
 *       pulls at {@link RivalPacing#sprintMatch()} of the player's pull, ignoring its lead cap,
 *       to win the first raid window.</li>
 * </ol>
 * Every move goes through the same {@link Rules} and {@link ChurnRules} calls a player's
 * commands do, so the rival can never do anything a player couldn't.
 *
 * <p>Deterministic: given the same camp, meter, time and random numbers, a turn always comes
 * out the same. The only random choice is where to place a new building.
 */
public final class RivalDirector {

    /** How many of the nearest free spots a new building picks from at random. */
    private static final int PLACEMENT_CHOICES = 4;

    private final Rules rules;
    private final ChurnRules churnRules;

    public RivalDirector(Rules rules, ChurnRules churnRules) {
        this.rules = rules;
        this.churnRules = churnRules;
    }

    /**
     * Takes one turn at {@code now}. {@code camp} is the rival's camp and {@code churn} the
     * shared meter, both already settled to {@code now}.
     */
    public Turn takeTurn(Camp camp, Churn churn, RivalPacing pacing, Instant now, RandomGenerator random) {
        if (camp.faction() != Faction.ASURA) {
            throw new IllegalArgumentException("The rival plays the asura side");
        }
        List<RivalMove> moves = new ArrayList<>();
        List<GameEvent> campEvents = new ArrayList<>();
        List<ChurnEvent> churnEvents = new ArrayList<>();
        Camp currentCamp = camp;
        Churn currentChurn = churn;

        ChurnResult rope = rope(currentCamp, currentChurn, pacing, now);
        if (rope != null) {
            currentCamp = rope.camp();
            currentChurn = rope.churn();
            churnEvents.addAll(rope.events());
            moves.add(RivalMove.rope(now, currentChurn.side(Faction.ASURA).shift().workers()));
        }

        Planned build = build(currentCamp, pacing, now, random);
        if (build != null) {
            currentCamp = build.result().camp();
            campEvents.addAll(build.result().events());
            moves.add(build.move());
        }

        Planned train = train(currentCamp, pacing, now);
        if (train != null) {
            currentCamp = train.result().camp();
            campEvents.addAll(train.result().events());
            moves.add(train.move());
        }

        Planned riders = trainRiders(currentCamp, pacing, now);
        if (riders != null) {
            currentCamp = riders.result().camp();
            campEvents.addAll(riders.result().events());
            moves.add(riders.move());
        }
        return new Turn(currentCamp, currentChurn, moves, campEvents, churnEvents);
    }

    /** How many workers the rival would send to an idle rope post now; 0 for none. */
    public int workersWanted(Camp camp, Churn churn, RivalPacing pacing, Instant now) {
        int slots = churnRules.workerSlots(camp);
        if (slots < 1 || churn.atLimit() || churn.side(Faction.ASURA).shift() != null) {
            return 0;
        }
        ChurnCatalog catalog = churnRules.catalog();
        double perWorker = catalog.pullPerWorkerPerHour(Faction.ASURA);
        Shift playerShift = churn.side(Faction.DEVA).shift();
        double playerPullNow = playerShift != null && playerShift.isPullingAt(now) ? playerShift.pullPerHour() : 0;
        double lead = churn.side(Faction.ASURA).totalPull() - churn.side(Faction.DEVA).totalPull();

        boolean sprinting = sprinting(churn, pacing);
        double match = sprinting ? pacing.sprintMatch() : pacing.pullMatch();
        int wanted = lead > pacing.leadCap() && !sprinting
                ? pacing.minWorkers()
                : Math.max(pacing.minWorkers(), (int) Math.ceil(playerPullNow * match / perWorker - 1e-9));
        long affordable = (long) Math.floor(camp.stock(Resource.GRAIN).amount()) / Math.max(1, catalog.grainPerWorker());
        return (int) Math.max(0, Math.min(Math.min(wanted, slots), affordable));
    }

    /** Whether the meter is close enough to the chapter's treasure for the rival to sprint. */
    public boolean sprinting(Churn churn, RivalPacing pacing) {
        return pacing.sprintWindow() > 0 && !churn.atLimit() && churn.progress() >= churn.limit() - pacing.sprintWindow();
    }

    private ChurnResult rope(Camp camp, Churn churn, RivalPacing pacing, Instant now) {
        int workers = workersWanted(camp, churn, pacing, now);
        if (workers < 1) {
            return null;
        }
        try {
            return churnRules.apply(churn, camp, new StartShift(Faction.ASURA, workers), now);
        } catch (ChurnViolation e) {
            return null;
        }
    }

    /** The first build step not yet done, or empty when the whole order is done. */
    public Optional<BuildStep> nextStep(Camp camp, RivalPacing pacing) {
        for (BuildStep step : pacing.buildOrder()) {
            List<Building> ofType = ofType(camp, step.type());
            if (ofType.size() < step.copy() || ofType.get(step.copy() - 1).targetLevel() < step.level()) {
                return Optional.of(step);
            }
        }
        return Optional.empty();
    }

    private Planned build(Camp camp, RivalPacing pacing, Instant now, RandomGenerator random) {
        if (camp.buildersBusy() >= camp.builders()) {
            return null;
        }
        Optional<BuildStep> next = nextStep(camp, pacing);
        if (next.isEmpty()) {
            return null;
        }
        BuildStep step = next.get();
        BuildingSpec spec = rules.catalog().spec(step.type());
        List<Building> ofType = ofType(camp, step.type());
        Command command;
        RivalMove move;
        Cost cost;
        if (ofType.size() < step.copy()) {
            Optional<int[]> spot = spot(camp, spec, random);
            if (spot.isEmpty()) {
                return null;
            }
            command = new PlaceBuilding(step.type(), spot.get()[0], spot.get()[1]);
            move = RivalMove.build(now, step.type());
            cost = spec.level(1).cost();
        } else {
            Building building = ofType.get(step.copy() - 1);
            int toLevel = building.level() + 1;
            if (toLevel > spec.maxLevel()) {
                return null;
            }
            command = new UpgradeBuilding(building.id());
            move = RivalMove.upgrade(now, step.type(), toLevel);
            cost = spec.level(toLevel).cost();
        }
        if (!affordable(camp, cost, pacing.grainReserve())) {
            return null;
        }
        return applyOrSkip(camp, command, now, move);
    }

    private Planned train(Camp camp, RivalPacing pacing, Instant now) {
        TrainingStatus status = rules.trainingStatus(camp);
        if (status.barracksLevel() < 1 || status.queueUsed() >= status.queueSlots()) {
            return null;
        }
        // Foot troops fill their share of the army; night raiders keep the rest (see trainRiders).
        int target = (int) Math.floor(status.armySpace() * pacing.armyFillShare() * (1 - pacing.raiderShare()));
        int raiderSpace = (camp.army().count(UnitType.NIGHT_RAIDER) + queued(camp, UnitType.NIGHT_RAIDER))
                * rules.unitCatalog().spec(UnitType.NIGHT_RAIDER).housing();
        int room = Math.min(target, status.armySpace()) - (status.armyUsed() - raiderSpace);
        if (room <= 0) {
            return null;
        }
        UnitSpec warrior = rules.unitCatalog().spec(UnitType.DANAVA_WARRIOR);
        UnitSpec slinger = rules.unitCatalog().spec(UnitType.DAITYA_SLINGER);
        int slingersHad = camp.army().count(UnitType.DAITYA_SLINGER) + queued(camp, UnitType.DAITYA_SLINGER);
        boolean wantSlinger = slinger.barracksLevel() <= status.barracksLevel()
                && slingersHad < Math.round(target * pacing.slingerShare());
        UnitSpec unit = wantSlinger ? slinger : warrior;

        // Past a small standing army, save up for the next build instead of training with every grain.
        long reserve = pacing.grainReserve();
        if (status.armyUsed() >= Math.ceil(status.armySpace() * pacing.minDefenseShare())) {
            reserve += nextStepGrain(camp, pacing);
        }
        int count = Math.min(room / unit.housing(), pacing.maxBatch());
        while (count > 0 && !affordable(camp, times(unit.cost(), count), reserve)) {
            count--;
        }
        if (count < 1) {
            return null;
        }
        return applyOrSkip(camp, new TrainUnits(unit.type(), count), now, RivalMove.train(now, unit.type(), count));
    }

    /** Keeps night raiders at about {@link RivalPacing#raiderShare()} of its army space, from its stable. */
    private Planned trainRiders(Camp camp, RivalPacing pacing, Instant now) {
        if (pacing.raiderShare() <= 0) {
            return null;
        }
        TrainingStatus status = rules.trainingStatus(camp);
        if (status.stableLevel() < 1 || status.stableUsed() >= status.stableSlots()) {
            return null;
        }
        UnitSpec raider = rules.unitCatalog().spec(UnitType.NIGHT_RAIDER);
        int wanted = (int) Math.round(status.armySpace() * pacing.armyFillShare() * pacing.raiderShare() / raider.housing());
        int had = camp.army().count(UnitType.NIGHT_RAIDER) + queued(camp, UnitType.NIGHT_RAIDER);
        int freeSpace = status.armySpace() - status.armyUsed();
        int count = Math.min(Math.min(wanted - had, status.riderCap() - status.ridersUsed()),
                Math.min(freeSpace / raider.housing(), pacing.maxBatch()));
        while (count > 0 && !affordable(camp, times(raider.cost(), count), pacing.grainReserve())) {
            count--;
        }
        if (count < 1) {
            return null;
        }
        return applyOrSkip(camp, new TrainUnits(UnitType.NIGHT_RAIDER, count), now,
                RivalMove.train(now, UnitType.NIGHT_RAIDER, count));
    }

    /** Grain the next build step costs; 0 when the build order is done. */
    private long nextStepGrain(Camp camp, RivalPacing pacing) {
        Optional<BuildStep> next = nextStep(camp, pacing);
        if (next.isEmpty()) {
            return 0;
        }
        BuildStep step = next.get();
        BuildingSpec spec = rules.catalog().spec(step.type());
        List<Building> ofType = ofType(camp, step.type());
        int toLevel = ofType.size() < step.copy() ? 1 : ofType.get(step.copy() - 1).level() + 1;
        return toLevel > spec.maxLevel() ? 0 : spec.level(toLevel).cost().grain();
    }

    /**
     * A free spot for a new building, close to the Sabha, picked at random from the few
     * nearest. Spots that leave a one-tile path around the building come first.
     */
    private Optional<int[]> spot(Camp camp, BuildingSpec spec, RandomGenerator random) {
        Building sabha = camp.sabha();
        BuildingSpec sabhaSpec = rules.catalog().spec(BuildingType.SABHA);
        double cx = sabha.x() + sabhaSpec.width() / 2.0;
        double cy = sabha.y() + sabhaSpec.height() / 2.0;
        for (int gap : new int[] {1, 0}) {
            List<int[]> spots = new ArrayList<>();
            for (int y = 0; y + spec.height() <= camp.mapHeight(); y++) {
                for (int x = 0; x + spec.width() <= camp.mapWidth(); x++) {
                    if (free(camp, spec, x, y, gap)) {
                        spots.add(new int[] {x, y});
                    }
                }
            }
            if (spots.isEmpty()) {
                continue;
            }
            spots.sort(Comparator
                    .comparingDouble((int[] s) -> distance(s, spec, cx, cy))
                    .thenComparingInt(s -> s[1])
                    .thenComparingInt(s -> s[0]));
            int choices = Math.min(PLACEMENT_CHOICES, spots.size());
            return Optional.of(spots.get(random.nextInt(choices)));
        }
        return Optional.empty();
    }

    private boolean free(Camp camp, BuildingSpec spec, int x, int y, int gap) {
        for (Building other : camp.buildings()) {
            BuildingSpec o = rules.catalog().spec(other.type());
            boolean overlaps = x - gap < other.x() + o.width()
                    && other.x() < x + spec.width() + gap
                    && y - gap < other.y() + o.height()
                    && other.y() < y + spec.height() + gap;
            if (overlaps) {
                return false;
            }
        }
        // Nothing goes on the poison.
        if (camp.onPoison(new Building("spot", spec.type(), x, y, 0, null), spec.width(), spec.height())) {
            return false;
        }
        return true;
    }

    private static double distance(int[] spot, BuildingSpec spec, double cx, double cy) {
        double dx = spot[0] + spec.width() / 2.0 - cx;
        double dy = spot[1] + spec.height() / 2.0 - cy;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private Planned applyOrSkip(Camp camp, Command command, Instant now, RivalMove move) {
        try {
            return new Planned(rules.apply(camp, command, now), move);
        } catch (RuleViolation e) {
            // The rules have the last word; the rival just waits for its next turn.
            return null;
        }
    }

    private static boolean affordable(Camp camp, Cost cost, long grainReserve) {
        return Math.floor(camp.stock(Resource.GRAIN).amount()) >= cost.grain() + grainReserve
                && Math.floor(camp.stock(Resource.TIMBER).amount()) >= cost.timber();
    }

    private static Cost times(Cost cost, int n) {
        return cost.times(n);
    }

    private static int queued(Camp camp, UnitType type) {
        return camp.army().queue().stream().filter(b -> b.type() == type).mapToInt(b -> b.remaining()).sum();
    }

    /** Buildings of one type, oldest first (b2 before b10). */
    private static List<Building> ofType(Camp camp, BuildingType type) {
        return camp.buildings().stream()
                .filter(b -> b.type() == type)
                .sorted(Comparator.comparingLong(b -> Long.parseLong(b.id().substring(1))))
                .toList();
    }

    private record Planned(CommandResult result, RivalMove move) {
    }

    /** The camp and meter after the turn, what the rival did, and every event it caused. */
    public record Turn(Camp camp, Churn churn, List<RivalMove> moves, List<GameEvent> campEvents,
                       List<ChurnEvent> churnEvents) {
        public Turn {
            moves = List.copyOf(moves);
            campEvents = List.copyOf(campEvents);
            churnEvents = List.copyOf(churnEvents);
        }
    }

}
