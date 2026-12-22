package com.churnofages.rules.catalog;

import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Cost;

import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Building data for the first playable version. The numbers are starting values to tune
 * in playtests.
 */
public final class BuildingCatalog {

    private final Map<BuildingType, BuildingSpec> specs;

    public BuildingCatalog(List<BuildingSpec> specs) {
        Map<BuildingType, BuildingSpec> byType = new EnumMap<>(BuildingType.class);
        for (BuildingSpec spec : specs) {
            byType.put(spec.type(), spec);
        }
        for (BuildingType type : BuildingType.values()) {
            if (!byType.containsKey(type)) {
                throw new IllegalArgumentException("Catalog is missing " + type);
            }
        }
        this.specs = Map.copyOf(byType);
    }

    public BuildingSpec spec(BuildingType type) {
        return specs.get(type);
    }

    public List<BuildingSpec> all() {
        return java.util.Arrays.stream(BuildingType.values()).map(specs::get).toList();
    }

    public static BuildingCatalog standard() {
        return new BuildingCatalog(List.of(
                new BuildingSpec(BuildingType.SABHA, "Sabha",
                        "The main hall. Sets the camp level, caps every other building's level and sets how much you can store.",
                        4, 4,
                        List.of(
                                level(1, 0, 0, Duration.ZERO, 0, 0, 1_500),
                                level(2, 600, 800, Duration.ofMinutes(8), 0, 0, 4_000),
                                level(3, 2_000, 2_500, Duration.ofMinutes(30), 0, 0, 10_000)),
                        List.of(1, 1, 1)),
                new BuildingSpec(BuildingType.FIELDS, "Fields",
                        "Grow grain, which feeds your units and rope workers.",
                        2, 2,
                        List.of(
                                level(1, 0, 80, Duration.ofSeconds(30), 240, 0, 0),
                                level(2, 60, 250, Duration.ofMinutes(3), 480, 0, 0),
                                level(3, 200, 700, Duration.ofMinutes(12), 900, 0, 0)),
                        List.of(2, 3, 4)),
                new BuildingSpec(BuildingType.TIMBER_YARD, "Timber yard",
                        "Cuts timber for buildings and the rope post.",
                        2, 2,
                        List.of(
                                level(1, 100, 0, Duration.ofSeconds(30), 0, 240, 0),
                                level(2, 300, 60, Duration.ofMinutes(3), 0, 480, 0),
                                level(3, 800, 200, Duration.ofMinutes(12), 0, 900, 0)),
                        List.of(2, 3, 4)),
                new BuildingSpec(BuildingType.BARRACKS, "Barracks",
                        "Trains guardians and sky archers. Each level adds army space and queue slots; level 2 unlocks sky archers.",
                        3, 3,
                        List.of(
                                level(1, 200, 300, Duration.ofMinutes(2), 0, 0, 0),
                                level(2, 500, 700, Duration.ofMinutes(8), 0, 0, 0),
                                level(3, 1_200, 1_600, Duration.ofMinutes(25), 0, 0, 0)),
                        List.of(1, 1, 2)),
                new BuildingSpec(BuildingType.WALL, "Wall",
                        "A wall segment. Walls slow raiders on their way to your buildings.",
                        1, 1,
                        List.of(
                                level(1, 0, 25, Duration.ofSeconds(10), 0, 0, 0),
                                level(2, 0, 80, Duration.ofMinutes(1), 0, 0, 0),
                                level(3, 30, 250, Duration.ofMinutes(4), 0, 0, 0)),
                        List.of(12, 24, 36)),
                new BuildingSpec(BuildingType.ROPE_POST, "Rope post",
                        "Workers stationed here pull Vasuki's rope and move the churn meter. More levels hold more workers.",
                        3, 2,
                        List.of(
                                level(1, 150, 250, Duration.ofMinutes(2), 0, 0, 0),
                                level(2, 400, 700, Duration.ofMinutes(8), 0, 0, 0),
                                level(3, 1_000, 1_800, Duration.ofMinutes(25), 0, 0, 0)),
                        List.of(1, 1, 1)),
                new BuildingSpec(BuildingType.STABLE, "Stable",
                        "Trains Gandharva riders in its own queue. Needs a level 2 Sabha. Each level holds more riders.",
                        3, 3,
                        List.of(
                                level(1, 400, 600, Duration.ofMinutes(6), 0, 0, 0),
                                level(2, 900, 1_300, Duration.ofMinutes(15), 0, 0, 0),
                                level(3, 2_000, 2_800, Duration.ofMinutes(35), 0, 0, 0)),
                        List.of(0, 1, 1)),
                // Not buildable (no camp may have one): it stands only on an altar raid's map.
                new BuildingSpec(BuildingType.ALTAR, "Shore altar",
                        "Where the treasures rise from the ocean. Break its ward to claim the treasure.",
                        2, 2,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                // Chapter two's treasure raid: the dais where the horse stands and the snares holding it.
                new BuildingSpec(BuildingType.DAIS, "Shore dais",
                        "Where the seven-headed horse stands, held by asura snares. Cut every snare to claim it.",
                        3, 3,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                new BuildingSpec(BuildingType.SNARE, "Snare stake",
                        "An asura stake holding one of the horse's ropes.",
                        1, 1,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                new BuildingSpec(BuildingType.RITUAL_GROUND, "Ritual ground",
                        "Makes and stores tapas, the spiritual energy that pays for containing the poison. Needs a level 2 Sabha.",
                        2, 2,
                        List.of(
                                ritual(1, 500, 700, Duration.ofMinutes(8), 30, 300),
                                ritual(2, 1_200, 1_600, Duration.ofMinutes(18), 60, 600),
                                ritual(3, 2_500, 3_200, Duration.ofMinutes(40), 100, 1_000)),
                        List.of(0, 1, 1)),
                new BuildingSpec(BuildingType.SIEGE_WORKSHOP, "Siege workshop",
                        "Builds siege units in its own queue, to break walls in raids. Needs a level 3 Sabha. Each level holds more.",
                        3, 3,
                        List.of(
                                level(1, 900, 1_400, Duration.ofMinutes(12), 0, 0, 0),
                                level(2, 2_000, 2_800, Duration.ofMinutes(30), 0, 0, 0),
                                level(3, 4_000, 5_000, Duration.ofMinutes(60), 0, 0, 0)),
                        List.of(0, 0, 1)),
                // Chapter four's treasure raid: the stockade the asuras built round Airavata's altar.
                new BuildingSpec(BuildingType.STOCKADE, "Stockade",
                        "Sharpened asura stakes round the shore altar. Break through to reach Airavata.",
                        1, 1,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                new BuildingSpec(BuildingType.STOCKADE_GATE, "Stockade gate",
                        "The stockade's one gate, barred from inside.",
                        1, 1,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                // Chapter five's gem raid: the altar where the gem floats, and the seal stones binding it.
                new BuildingSpec(BuildingType.GEM_ALTAR, "Shore altar",
                        "Where the Kaustubha gem floats, bound by asura seal stones. Break every seal to claim it.",
                        2, 2,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                new BuildingSpec(BuildingType.SEAL_STONE, "Seal stone",
                        "An asura seal stone chained to the gem.",
                        1, 1,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                // Chapter five's tree raid: the altar the tree grows from, and the thorn hedge round it.
                new BuildingSpec(BuildingType.TREE_ALTAR, "Shore altar",
                        "Where the Parijata tree grows. Break its ward to claim the tree.",
                        2, 2,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                new BuildingSpec(BuildingType.THORN_HEDGE, "Thorn hedge",
                        "An asura hedge of black thorn round the tree's altar.",
                        1, 1,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                new BuildingSpec(BuildingType.THORN_GATE, "Thorn gate",
                        "The thorn hedge's one gate, woven shut.",
                        1, 1,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                // Chapter six: ore, stored under the Sabha's cap like grain and timber.
                new BuildingSpec(BuildingType.ORE_PIT, "Ore pit",
                        "Digs ore, which the forge turns into better arms. Needs a level 3 Sabha. You can have two.",
                        2, 2,
                        List.of(
                                orePit(1, 600, 900, Duration.ofMinutes(10), 120),
                                orePit(2, 1_400, 2_000, Duration.ofMinutes(25), 240),
                                orePit(3, 3_000, 4_200, Duration.ofMinutes(50), 400)),
                        List.of(0, 0, 2)),
                new BuildingSpec(BuildingType.FORGE, "Forge",
                        "Forges better weapons and armour for all your troops, one job at a time. Needs a level 3 Sabha.",
                        2, 2,
                        List.of(
                                new LevelSpec(1, new Cost(1_000, 1_500), Duration.ofMinutes(15), 0, 0, 0),
                                new LevelSpec(2, new Cost(2_200, 3_000, 0, 300), Duration.ofMinutes(35), 0, 0, 0),
                                new LevelSpec(3, new Cost(4_500, 5_500, 0, 800), Duration.ofMinutes(70), 0, 0, 0)),
                        List.of(0, 0, 1)),
                // Chapter six: the watchtower warns of the rival's raids; how far ahead is in Watchtower.
                new BuildingSpec(BuildingType.WATCHTOWER, "Watchtower",
                        "Warns you when the asuras are coming to raid, before they land. It doesn't shoot. "
                                + "Needs a level 2 Sabha. You can have one.",
                        2, 2,
                        List.of(
                                level(1, 300, 500, Duration.ofMinutes(5), 0, 0, 0),
                                level(2, 800, 1_200, Duration.ofMinutes(15), 0, 0, 0),
                                level(3, 1_800, 2_500, Duration.ofMinutes(35), 0, 0, 0)),
                        List.of(0, 1, 1)),
                // Chapter six's tree raid: the Kalpavriksha's altar and the asura fire braziers round it.
                new BuildingSpec(BuildingType.KALPA_ALTAR, "Shore altar",
                        "Where the Kalpavriksha grows. Break its ward to claim the tree.",
                        2, 2,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                new BuildingSpec(BuildingType.FIRE_BRAZIER, "Fire brazier",
                        "An asura fire brazier. While any burns, the guards heal.",
                        1, 1,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0)),
                // The finale's raid: the altar the amrita's pot waits on, inside the asuras' stockade.
                new BuildingSpec(BuildingType.AMRITA_ALTAR, "Shore altar",
                        "Where the amrita waits. Break its ward to take the pot.",
                        2, 2,
                        List.of(level(1, 0, 0, Duration.ofSeconds(1), 0, 0, 0)),
                        List.of(0, 0, 0))));
    }

    private static LevelSpec level(int level, long grain, long timber, Duration time,
                                   long grainPerHour, long timberPerHour, long storageCap) {
        return new LevelSpec(level, new Cost(grain, timber), time, grainPerHour, timberPerHour, storageCap);
    }

    private static LevelSpec orePit(int level, long grain, long timber, Duration time, long orePerHour) {
        return new LevelSpec(level, new Cost(grain, timber), time, 0, 0, 0, 0, 0, orePerHour);
    }

    private static LevelSpec ritual(int level, long grain, long timber, Duration time, long tapasPerHour,
                                    long tapasStorage) {
        return new LevelSpec(level, new Cost(grain, timber), time, 0, 0, 0, tapasPerHour, tapasStorage);
    }
}
