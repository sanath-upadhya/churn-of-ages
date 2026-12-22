package com.churnofages.server.api;

import com.churnofages.rules.Rules;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidResult;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.server.raid.RaidService.RaidState;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The JSON shapes for raids. */
public final class RaidViews {

    private RaidViews() {
    }

    /** GET /api/raids/current: the running raid, or the one that just ended, or null. */
    public record CurrentRaidView(Instant serverTime, RaidView raid) {
    }

    /**
     * A raid as of {@code serverTime}, or as it ended. Positions are in map tiles, the same
     * grid as the camp map; fighters stand at fractional tiles.
     */
    public record RaidView(
            String id,
            String status,
            String target,
            boolean hasChampion,
            int raiderSpeedPercent,
            Instant serverTime,
            Instant startedAt,
            Instant endsAt,
            long tick,
            long durationTicks,
            long tickMillis,
            int mapWidth,
            int mapHeight,
            double dropZoneDepth,
            int maxDrop,
            List<TroopView> troops,
            ChampionView champion,
            AstraView astra,
            int destructionPercent,
            long lootGrain,
            long lootTimber,
            long lootTapas,
            long lootOre,
            Views.ForgeView raiderForge,
            List<FighterView> fighters,
            List<StructureView> structures,
            List<Views.TileView> poisoned,
            double poisonDamagePerSecond,
            ResultView result,
            int spellbound) {

        static RaidView of(RaidState state, Rules rules) {
            var doc = state.doc();
            return of(doc.getId(), doc.getStatus().name(), doc.getTarget().name(), state.serverTime(),
                    doc.getStartedAt(), state.battle(), rules, doc.getSpellbound());
        }

        static RaidView of(String id, String status, String target, Instant serverTime, Instant startedAt,
                           Battle battle, Rules rules) {
            return of(id, status, target, serverTime, startedAt, battle, rules, 0);
        }

        /**
         * A battle as it stands at its current tick. {@code status} is ACTIVE or FINISHED for a
         * player's raid, REPLAY for a rival raid being watched back; {@code target} is CAMP or ALTAR.
         * {@code spellbound} counts the rival's troops Mohini's spell kept out of a raid on its camp.
         */
        static RaidView of(String id, String status, String target, Instant serverTime, Instant startedAt,
                           Battle battle, Rules rules, int spellbound) {
            RaidSettings settings = battle.settings();
            List<TroopView> troops = new ArrayList<>();
            Map<UnitType, Integer> remaining = battle.remaining();
            battle.setup().attackers().forEach((type, brought) -> {
                var spec = rules.unitCatalog().spec(type);
                troops.add(new TroopView(type, spec.name(), brought, remaining.getOrDefault(type, 0),
                        spec.hitpoints(), spec.damagePerSecond(), spec.range()));
            });
            RaidSettings.ChampionSpec c = battle.champion();
            RaidSettings.AstraSpec a = battle.astra();
            Battle.AstraBlast blast = battle.astraBlast();
            RaidResult result = battle.result();
            return new RaidView(
                    id,
                    status,
                    target,
                    battle.hasChampion(),
                    battle.setup().raiderSpeedPercent(),
                    serverTime,
                    startedAt,
                    startedAt.plusMillis(settings.durationTicks() * settings.tickMillis()),
                    battle.tick(),
                    settings.durationTicks(),
                    settings.tickMillis(),
                    battle.mapWidth(),
                    battle.mapHeight(),
                    settings.dropZoneDepth(),
                    settings.maxDropPerInput(),
                    troops,
                    new ChampionView(c.name(), c.description(), c.hitpoints(), battle.championState().name()),
                    new AstraView(a.name(), a.description(), a.radius(), battle.astrasLeft() == 0,
                            blast == null ? null : blast.tick(), blast == null ? null : blast.x(),
                            blast == null ? null : blast.y(), battle.setup().astra().blasts(),
                            battle.astraBlasts().size(), battle.setup().astra().rechargeTicks(),
                            battle.astraReadyAtTick(), battle.setup().astra().tapasPerExtra()),
                    battle.destructionPercent(),
                    battle.lootGrain(),
                    battle.lootTimber(),
                    battle.lootTapas(),
                    battle.lootOre(),
                    Views.ForgeView.of(battle.setup().raiderForge()),
                    battle.fighters().stream().map(f -> FighterView.of(f, battle, rules)).toList(),
                    battle.structures().stream().map(s -> StructureView.of(s, rules)).toList(),
                    battle.poisoned().stream().map(t -> new Views.TileView(t.x(), t.y())).toList(),
                    settings.poisonDamagePerSecond(),
                    result == null ? null : ResultView.of(result, rules),
                    spellbound);
        }
    }

    /** Troops the raider brought of one type: how many, and how many still wait to be dropped. */
    public record TroopView(UnitType type, String name, int brought, int remaining, int hitpoints,
                            int damagePerSecond, int range) {
    }

    /** {@code state} is READY (not dropped yet), ON_FIELD or FALLEN. */
    public record ChampionView(String name, String description, int hitpoints, String state) {
    }

    /**
     * The champion's astra. {@code used} is true once every blast allowed is fired; {@code firedAtTick},
     * {@code x} and {@code y} are the latest blast's. From chapter five tapas buys extra blasts:
     * {@code blasts} counts all allowed (the free one included), {@code fired} those fired so far,
     * {@code readyAtTick} is when the next may be fired (null with none left), and
     * {@code tapasPerExtra} what each blast after the first costs, paid when the raid ends.
     */
    public record AstraView(String name, String description, double radius, boolean used, Long firedAtTick,
                            Double x, Double y, int blasts, int fired, int rechargeTicks, Long readyAtTick,
                            long tapasPerExtra) {
    }

    /**
     * {@code side} is RAIDER or DEFENDER; {@code type} is null for the champion. {@code gem} is true
     * for a champion who wears the Kaustubha gem.
     */
    public record FighterView(String id, String side, UnitType type, String name, boolean champion, double x,
                              double y, double hp, double maxHp, boolean gem) {
        static FighterView of(Battle.FighterView f, Battle battle, Rules rules) {
            Faction faction = f.side() == Battle.Side.RAIDER ? battle.raiderFaction()
                    : battle.raiderFaction() == Faction.DEVA ? Faction.ASURA : Faction.DEVA;
            String name = f.champion() ? battle.settings().champion(faction).name()
                    : rules.unitCatalog().spec(f.unit()).name();
            boolean gem = f.champion() && (f.side() == Battle.Side.RAIDER ? battle.setup().astra().gem()
                    : battle.setup().defender().holds(com.churnofages.rules.churn.Treasure.KAUSTUBHA));
            return new FighterView(f.id(), f.side().name(), f.unit(), name, f.champion(), round(f.x()), round(f.y()),
                    round(f.hp()), f.maxHp(), gem);
        }
    }

    public record StructureView(String id, BuildingType type, String name, int x, int y, int width, int height,
                                int level, double hp, double maxHp, boolean destroyed) {
        static StructureView of(Battle.StructureView s, Rules rules) {
            return new StructureView(s.id(), s.type(), rules.catalog().spec(s.type()).name(), s.x(), s.y(),
                    s.width(), s.height(), s.level(), round(s.hp()), s.maxHp(), s.destroyed());
        }
    }

    /** How the raid ended. {@code reason} is TIME_UP, RETREAT, ALL_DESTROYED or RAIDERS_GONE. */
    public record ResultView(String reason, boolean victory, int destructionPercent, boolean sabhaDestroyed,
                             long lootGrain, long lootTimber, long lootTapas, List<LossView> raiderLosses,
                             List<LossView> defenderLosses, boolean championFell, int wallsBroken,
                             long astraTapas, List<LossView> raiderReturned, List<LossView> defenderReturned,
                             long lootOre) {
        static ResultView of(RaidResult r, Rules rules) {
            return new ResultView(r.reason().name(), r.victory(), r.destructionPercent(), r.sabhaDestroyed(),
                    r.lootGrain(), r.lootTimber(), r.lootTapas(), losses(r.attackerLosses(), rules), losses(r.defenderLosses(), rules),
                    r.championFell(), r.wallsBroken().size(), r.astraTapas(), losses(r.attackerReturned(), rules),
                    losses(r.defenderReturned(), rules), r.lootOre());
        }
    }

    public record LossView(UnitType type, String name, int count) {
    }

    private static List<LossView> losses(Map<UnitType, Integer> losses, Rules rules) {
        List<LossView> out = new ArrayList<>();
        for (UnitType type : UnitType.values()) {
            int n = losses.getOrDefault(type, 0);
            if (n > 0) {
                out.add(new LossView(type, rules.unitCatalog().spec(type).name(), n));
            }
        }
        return out;
    }

    /** Two decimals is plenty for drawing, and keeps the polled JSON small. */
    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
