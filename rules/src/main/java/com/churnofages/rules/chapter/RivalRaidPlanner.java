package com.churnofages.rules.chapter;

import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.catalog.UnitSpec;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.AstraPower;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidInput;
import com.churnofages.rules.raid.RaidResult;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSetup;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * How the computer-run rival raids the player's camp. It picks the spot on the edge nearest the
 * player's Sabha, lands its troops there a few at a time, and lets the battle run to its end.
 * The whole raid is worked out at once on the server; the player watches it afterwards as a replay.
 */
public final class RivalRaidPlanner {

    /** Ticks between the rival's drops: half a second at the standard tick. */
    static final int TICKS_BETWEEN_DROPS = 5;

    private final RaidRules raidRules;
    private final UnitCatalog units;

    public RivalRaidPlanner(RaidRules raidRules, UnitCatalog units) {
        this.raidRules = raidRules;
        this.units = units;
    }

    /** A rough measure of an army's fighting strength: hitpoints times damage, summed. */
    public double strength(Map<UnitType, Integer> army) {
        double total = 0;
        for (Map.Entry<UnitType, Integer> e : army.entrySet()) {
            UnitSpec spec = units.spec(e.getKey());
            total += e.getValue() * (double) spec.hitpoints() * spec.damagePerSecond();
        }
        return total;
    }

    /** The share of each of the camp's trained troop types it would bring, rounded up. */
    public Map<UnitType, Integer> share(Camp camp, double share) {
        Map<UnitType, Integer> party = new EnumMap<>(UnitType.class);
        camp.army().units().forEach((type, n) -> {
            if (n > 0 && type.faction() == camp.faction()) {
                party.put(type, Math.min(n, (int) Math.ceil(n * share)));
            }
        });
        return party;
    }

    /**
     * Whether the rival raids now. The first raid for a treasure goes ahead whenever it has troops;
     * after that only when its raiding party beats the player's army by the margin.
     */
    public boolean raids(Map<UnitType, Integer> party, Camp target, double margin, boolean first) {
        double attack = strength(party);
        if (attack <= 0) {
            return false;
        }
        return first || attack >= margin * strength(target.army().units());
    }

    /** Plays the rival's raid on {@code target} from start to end, at the usual speed. */
    public Planned plan(long seed, Camp target, Map<UnitType, Integer> party) {
        return plan(seed, target, party, 0);
    }

    /**
     * Plays the rival's raid on {@code target} from start to end, without its champion.
     *
     * @param speedPercent how much faster than usual its troops move: the horse's bonus while it holds it
     */
    public Planned plan(long seed, Camp target, Map<UnitType, Integer> party, int speedPercent) {
        return plan(seed, target, party, speedPercent, false);
    }

    /**
     * Plays the rival's raid on {@code target} from start to end. With its champion, Durjaya lands
     * once half the troops are down, and fires his astra at the thickest group of defenders.
     *
     * @param speedPercent how much faster than usual its troops move: the horse's bonus while it holds it
     * @param champion     whether Durjaya leads the raid (chapter three on)
     */
    public Planned plan(long seed, Camp target, Map<UnitType, Integer> party, int speedPercent, boolean champion) {
        return plan(seed, target, party, speedPercent, champion, false);
    }

    /**
     * As {@link #plan(long, Camp, Map, int, boolean)}, with {@code tree} true while the rival holds
     * the Parijata tree, so a share of its fallen troops come back after the raid.
     */
    public Planned plan(long seed, Camp target, Map<UnitType, Integer> party, int speedPercent, boolean champion,
                        boolean tree) {
        return plan(seed, target, party, speedPercent, champion, tree, AstraPower.ONE);
    }

    /**
     * As {@link #plan(long, Camp, Map, int, boolean, boolean)}, with what Durjaya may fire: from
     * chapter five a second gust, which he fires once it has recharged and is worth it.
     */
    public Planned plan(long seed, Camp target, Map<UnitType, Integer> party, int speedPercent, boolean champion,
                        boolean tree, AstraPower astra) {
        return plan(seed, target, party, speedPercent, champion, tree, astra, com.churnofages.rules.model.Forge.NONE);
    }

    /**
     * As {@link #plan(long, Camp, Map, int, boolean, boolean, AstraPower)}, with the rival's forge
     * levels (chapter six on), which make its troops and stone-throwers hit harder and last longer.
     */
    public Planned plan(long seed, Camp target, Map<UnitType, Integer> party, int speedPercent, boolean champion,
                        boolean tree, AstraPower astra, com.churnofages.rules.model.Forge forge) {
        RaidSetup setup = new RaidSetup(seed, target, party, speedPercent, champion, astra, tree, forge);
        Battle battle = raidRules.start(setup);
        double[] spot = dropSpot(battle);
        List<RaidInput> inputs = new ArrayList<>();
        int drops = 0;
        for (UnitType type : UnitType.values()) {
            int n = party.getOrDefault(type, 0);
            drops += (n + battle.settings().maxDropPerInput() - 1) / battle.settings().maxDropPerInput();
        }
        int championAfter = champion ? Math.max(0, drops / 2) : -1;
        int dropped = 0;
        long tick = 0;
        for (UnitType type : UnitType.values()) {
            while (!battle.ended() && battle.remaining().getOrDefault(type, 0) > 0) {
                battle.runTo(tick);
                if (battle.ended()) {
                    break;
                }
                if (dropped == championAfter) {
                    tick = championStep(battle, inputs, spot, tick);
                    battle.runTo(tick);
                    if (battle.ended()) {
                        break;
                    }
                }
                fireIfWorthIt(battle, inputs, tick, ASTRA_GROUP);
                int count = Math.min(battle.settings().maxDropPerInput(), battle.remaining().get(type));
                RaidInput drop = new RaidInput.DropTroops(tick, type, count, spot[0], spot[1]);
                battle.apply(drop);
                inputs.add(drop);
                dropped++;
                tick += TICKS_BETWEEN_DROPS;
            }
        }
        if (champion && battle.championState() == Battle.ChampionState.READY && !battle.ended()) {
            battle.runTo(tick);
            if (!battle.ended()) {
                tick = championStep(battle, inputs, spot, tick);
            }
        }
        // Then the battle runs on; the astra goes at a big enough group, or at any group once the
        // troops have had a while to reach the defenders.
        long lastCall = tick + ASTRA_PATIENCE_TICKS;
        while (!battle.ended() && tick < battle.settings().durationTicks()) {
            battle.runTo(tick);
            if (battle.ended()) {
                break;
            }
            fireIfWorthIt(battle, inputs, tick, tick >= lastCall ? 1 : ASTRA_GROUP);
            tick += TICKS_BETWEEN_DROPS;
        }
        battle.runTo(battle.settings().durationTicks());
        return new Planned(setup, List.copyOf(inputs), battle.result());
    }

    /** Defenders the astra waits for in one blast, before it settles for fewer. */
    static final int ASTRA_GROUP = 3;

    /** How long after Durjaya lands the astra waits for a big group: 20 seconds at the standard tick. */
    static final int ASTRA_PATIENCE_TICKS = 200;

    /** Lands the champion on the spot, and returns the tick for the next drop. */
    private static long championStep(Battle battle, List<RaidInput> inputs, double[] spot, long tick) {
        RaidInput drop = new RaidInput.DropChampion(tick, spot[0], spot[1]);
        battle.apply(drop);
        inputs.add(drop);
        return tick + TICKS_BETWEEN_DROPS;
    }

    /** Fires the astra where it would hit the most defenders, if that's at least {@code least}. */
    private static void fireIfWorthIt(Battle battle, List<RaidInput> inputs, long tick, int least) {
        Long ready = battle.astraReadyAtTick();
        if (ready == null || tick < ready || battle.championState() != Battle.ChampionState.ON_FIELD) {
            return;
        }
        double[] aim = thickestGroup(battle);
        if (aim == null || aim[2] < least) {
            return;
        }
        RaidInput fire = new RaidInput.FireAstra(tick, aim[0], aim[1]);
        battle.apply(fire);
        inputs.add(fire);
    }

    /**
     * Where the astra would hit the most standing defenders: centred on one of them. Returns x, y
     * and how many it would hit, or null with no defender standing.
     */
    static double[] thickestGroup(Battle battle) {
        double r = battle.astra().radius();
        List<Battle.FighterView> defenders = battle.fighters().stream()
                .filter(f -> f.side() == Battle.Side.DEFENDER && f.hp() > 0).toList();
        double[] best = null;
        for (Battle.FighterView d : defenders) {
            int hits = 0;
            for (Battle.FighterView o : defenders) {
                if (Math.hypot(o.x() - d.x(), o.y() - d.y()) <= r) {
                    hits++;
                }
            }
            if (best == null || hits > best[2]) {
                best = new double[]{d.x(), d.y(), hits};
            }
        }
        return best;
    }

    /** The landing spot on the drop band nearest the target's Sabha (or the map's middle). */
    static double[] dropSpot(Battle battle) {
        double cx = battle.mapWidth() / 2.0;
        double cy = battle.mapHeight() / 2.0;
        Battle.StructureView sabha = battle.structures().stream()
                .filter(st -> st.type() == BuildingType.SABHA).findFirst().orElse(null);
        if (sabha != null) {
            cx = sabha.x() + sabha.width() / 2.0;
            cy = sabha.y() + sabha.height() / 2.0;
        }
        double[] best = null;
        double bestDistance = Double.MAX_VALUE;
        double w = battle.mapWidth();
        double h = battle.mapHeight();
        for (double inset = 0.5; inset < battle.settings().dropZoneDepth(); inset += 0.5) {
            for (double t = 0.5; t <= Math.max(w, h) - 0.5; t += 0.5) {
                double[][] candidates = {{t, inset}, {t, h - inset}, {inset, t}, {w - inset, t}};
                for (double[] c : candidates) {
                    if (!battle.inDropZone(c[0], c[1])) {
                        continue;
                    }
                    double d = Math.hypot(c[0] - cx, c[1] - cy);
                    if (d < bestDistance) {
                        bestDistance = d;
                        best = c;
                    }
                }
            }
        }
        if (best == null) {
            throw new IllegalStateException("No free spot on the drop band");
        }
        return best;
    }

    /** A rival raid worked out in full: what it brought, what it did, and how it ended. */
    public record Planned(RaidSetup setup, List<RaidInput> inputs, RaidResult result) {
    }
}
