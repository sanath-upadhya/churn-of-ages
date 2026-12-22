package com.churnofages.server;

import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.server.camp.CampRepository;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.churn.CampaignDocument;
import com.churnofages.server.churn.CampaignDocument.ChurnDoc;
import com.churnofages.server.churn.CampaignDocument.RisenDoc;
import com.churnofages.server.churn.CampaignRepository;
import com.churnofages.server.churn.ChurnService;
import com.churnofages.server.raid.DefenseRepository;
import com.churnofages.server.raid.RaidRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kamadhenu through the API, against a real MongoDB in Docker. Skipped without Docker. Seeds
 * are fixed and the clock is moved by hand. Kamadhenu's rise is written straight into the
 * campaign, so the tests don't have to pull the meter to 15% first.
 */
@SpringBootTest(properties = "auth.jwt-secret=test-secret-test-secret-test-secret-0123")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import({GameApiTest.Config.class, RaidApiTest.FixedSeeds.class})
class ChapterApiTest {

    private static final String PLAYER = "test-player-0005";
    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private GameApiTest.MutableClock clock;

    @Autowired
    private CampRepository camps;

    @Autowired
    private CampaignRepository campaigns;

    @Autowired
    private RaidRepository raids;

    @Autowired
    private DefenseRepository defenses;

    @Autowired
    private CampService campService;

    @Autowired
    private ChurnService churnService;

    @BeforeEach
    void reset() {
        camps.deleteAll();
        campaigns.deleteAll();
        raids.deleteAll();
        defenses.deleteAll();
        clock.set(T0);
    }

    /** Gives the player troops at home, and strips the rival to its Sabha with the given warriors. */
    private void armies(int guardians, int rivalWarriors) {
        campService.change(PLAYER, (camp, now) -> camp.withArmy(
                Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, guardians))));
        churnService.changeRivalCamp(PLAYER, (camp, now) -> camp
                .withBuildings(camp.buildings().stream().filter(b -> b.type() == BuildingType.SABHA).toList())
                .withArmy(rivalWarriors == 0 ? Army.EMPTY
                        : Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, rivalWarriors))));
    }

    /** Kamadhenu rises now, with the first raid window going to {@code firstRaid}. */
    private void kamadhenuRises(Faction firstRaid) throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        doc.setChurn(new ChurnDoc(c.progress(), c.limit(), c.asOf(), c.sides(),
                List.of(new RisenDoc(Treasure.KAMADHENU, clock.instant(), 900, 600, firstRaid))));
        campaigns.save(doc);
    }

    @Test
    void beforeItRisesThereIsNothingToRaid() throws Exception {
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.treasure").value("Kamadhenu"))
                .andExpect(jsonPath("$.chapter").value(1))
                .andExpect(jsonPath("$.treasureKey").value("KAMADHENU"))
                .andExpect(jsonPath("$.status").value("NOT_RISEN"))
                .andExpect(jsonPath("$.altarOpen").value(false));

        armies(2, 0);
        startRaid("{\"units\":{\"GUARDIAN\":2},\"target\":\"ALTAR\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALTAR_CLOSED"));
        startRaid("{\"units\":{\"GUARDIAN\":2},\"target\":\"MOON\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void winningTheAltarRaidClaimsKamadhenuAndItsGrainBonus() throws Exception {
        armies(6, 4);
        kamadhenuRises(Faction.DEVA);

        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.status").value("AT_ALTAR"))
                .andExpect(jsonPath("$.playerWindow").value(true))
                .andExpect(jsonPath("$.altarOpen").value(true))
                .andExpect(jsonPath("$.windowEndsAt").value("2026-12-18T00:15:00Z"))
                .andExpect(jsonPath("$.guards[0].type").value("DANAVA_WARRIOR"))
                .andExpect(jsonPath("$.guards[0].count").value(2));

        double rateBefore = grainRate();
        startRaid("{\"units\":{\"GUARDIAN\":6},\"target\":\"ALTAR\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.target").value("ALTAR"))
                .andExpect(jsonPath("$.hasChampion").value(true))
                .andExpect(jsonPath("$.structures[?(@.type == 'ALTAR')]", hasSize(1)));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.altarRaidUnderWay").value(true));
        dropSix();
        input("{\"kind\":\"DROP_CHAMPION\",\"x\":0.5,\"y\":9}").andExpect(status().isOk());

        clock.advance(Duration.ofMinutes(4));
        mvc.perform(get("/api/raids/current").with(player()))
                .andExpect(jsonPath("$.raid.status").value("FINISHED"))
                .andExpect(jsonPath("$.raid.result.victory").value(true))
                .andExpect(jsonPath("$.raid.result.lootGrain").value(0));

        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.status").value("HELD_BY_YOU"))
                .andExpect(jsonPath("$.holdEndsAt").exists())
                .andExpect(jsonPath("$.grainBonusPercent").value(25));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.treasures[0]").value("KAMADHENU"));
        assertThat(grainRate()).isEqualTo(rateBefore * 1.25);
    }

    @Test
    void whenTheRivalGetsTheWindowItTakesKamadhenuAndARaidOnItsCampStealsItBack() throws Exception {
        armies(6, 0);
        kamadhenuRises(Faction.ASURA);

        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.status").value("HELD_BY_RIVAL"))
                .andExpect(jsonPath("$.altarOpen").value(false));
        assertThat(campaigns.findByPlayerId(PLAYER).orElseThrow().getRival().camp().treasures())
                .containsExactly(Treasure.KAMADHENU);

        startRaid("{\"units\":{\"GUARDIAN\":6}}").andExpect(status().isOk());
        dropSix();
        input("{\"kind\":\"DROP_CHAMPION\",\"x\":0.5,\"y\":7}").andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(4));
        mvc.perform(get("/api/raids/current").with(player()))
                .andExpect(jsonPath("$.raid.result.victory").value(true));

        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.status").value("HELD_BY_YOU"));
        assertThat(campaigns.findByPlayerId(PLAYER).orElseThrow().getRival().camp().treasures()).isEmpty();
    }

    @Test
    void theRivalRaidsAnUndefendedHolderAndThePlayerCanWatchTheReplay() throws Exception {
        armies(6, 0);
        kamadhenuRises(Faction.ASURA);
        // Steal it, then leave the camp empty while the rival trains a big party.
        startRaid("{\"units\":{\"GUARDIAN\":6}}").andExpect(status().isOk());
        dropSix();
        input("{\"kind\":\"DROP_CHAMPION\",\"x\":0.5,\"y\":7}").andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(4));
        mvc.perform(get("/api/raids/current").with(player())).andExpect(jsonPath("$.raid.result.victory").value(true));
        mvc.perform(post("/api/raids/current/dismiss").with(player())).andExpect(status().isOk());
        mvc.perform(get("/api/chapter").with(player())).andExpect(jsonPath("$.status").value("HELD_BY_YOU"));
        armies(0, 20);

        clock.advance(Duration.ofMinutes(6));
        String chapter = mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.status").value("HELD_BY_RIVAL"))
                .andExpect(jsonPath("$.defenses", hasSize(1)))
                .andExpect(jsonPath("$.defenses[0].held").value(false))
                .andExpect(jsonPath("$.defenses[0].tookTreasure").value(true))
                .andExpect(jsonPath("$.defenses[0].seen").value(false))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.treasures", hasSize(0)));

        String id = JsonPath.read(chapter, "$.defenses[0].id");
        mvc.perform(get("/api/defenses/" + id + "/replay?tick=0").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPLAY"))
                .andExpect(jsonPath("$.hasChampion").value(false))
                .andExpect(jsonPath("$.tick").value(0))
                .andExpect(jsonPath("$.fighters", hasSize(lessThanOrEqualTo(3))));
        mvc.perform(get("/api/defenses/" + id + "/replay?tick=5000").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tick", lessThanOrEqualTo(1800)))
                .andExpect(jsonPath("$.result.victory").value(true));
        mvc.perform(get("/api/defenses/nope/replay?tick=0").with(player()))
                .andExpect(status().isNotFound());

        // The whole replay in one answer, frame for frame the same as asking tick by tick.
        String all = mvc.perform(get("/api/defenses/" + id + "/replay/frames").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.everyTicks").value(10))
                .andExpect(jsonPath("$.frames[0].tick").value(0))
                .andReturn().getResponse().getContentAsString();
        List<Integer> ticks = JsonPath.read(all, "$.frames[*].tick");
        int end = JsonPath.read(all, "$.frames[-1].tick");
        assertThat(ticks).isSorted().doesNotHaveDuplicates();
        assertThat(JsonPath.<Boolean>read(all, "$.frames[-1].result.victory")).isTrue();
        for (int i : new int[]{1, ticks.size() / 2, ticks.size() - 1}) {
            String one = mvc.perform(get("/api/defenses/" + id + "/replay?tick=" + ticks.get(i)).with(player()))
                    .andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<Object>read(all, "$.frames[" + i + "].fighters"))
                    .isEqualTo(JsonPath.read(one, "$.fighters"));
            assertThat(JsonPath.<Object>read(all, "$.frames[" + i + "].structures"))
                    .isEqualTo(JsonPath.read(one, "$.structures"));
        }
        assertThat(end).isLessThanOrEqualTo(1800);
        mvc.perform(get("/api/defenses/nope/replay/frames").with(player()))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/defenses/" + id + "/seen").with(player())).andExpect(status().isOk());
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.defenses[0].seen").value(true));
    }

    @Test
    void holdingItForThirtyMinutesFinishesTheChapterAndStartsChapterTwo() throws Exception {
        armies(6, 0);
        kamadhenuRises(Faction.DEVA);
        startRaid("{\"units\":{\"GUARDIAN\":6},\"target\":\"ALTAR\"}").andExpect(status().isOk());
        dropSix();
        clock.advance(Duration.ofMinutes(4));
        mvc.perform(get("/api/raids/current").with(player())).andExpect(jsonPath("$.raid.result.victory").value(true));
        // A big army at home turns away whatever the rival sends.
        campService.change(PLAYER, (camp, now) -> camp.withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, 60))));

        clock.advance(Duration.ofMinutes(31));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(2))
                .andExpect(jsonPath("$.treasureKey").value("UCHCHAIHSHRAVAS"))
                .andExpect(jsonPath("$.status").value("NOT_RISEN"))
                .andExpect(jsonPath("$.completed[0].chapter").value(1))
                .andExpect(jsonPath("$.completed[0].treasure").value("Kamadhenu"))
                .andExpect(jsonPath("$.completed[0].wonAt").exists());
        // Kamadhenu stays, a second builder joins, and the meter runs on to the horse at 30%.
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.treasures[0]").value("KAMADHENU"))
                .andExpect(jsonPath("$.camp.builders").value(2));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.limit").value(3000.0));

        // In chapter two the rival raids for loot when it is strong enough: here, against an empty camp.
        armies(0, 30);
        clock.advance(Duration.ofMinutes(26));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(2))
                .andExpect(jsonPath("$.defenses[0].held").value(false))
                .andExpect(jsonPath("$.defenses[0].tookTreasure").value(false));
    }

    /** Chapter two, with the horse risen now and the first raid window going to the player. */
    private void horseRises() throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        doc.setChapter(2);
        doc.setChurn(new ChurnDoc(c.progress(), 3000, c.asOf(), c.sides(),
                List.of(new RisenDoc(Treasure.UCHCHAIHSHRAVAS, clock.instant(), 900, 600, Faction.DEVA))));
        campaigns.save(doc);
    }

    @Test
    void cuttingTheSnaresClaimsTheHorseAndItsRaidSpeed() throws Exception {
        armies(9, 0);
        horseRises();
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(2))
                .andExpect(jsonPath("$.treasureKey").value("UCHCHAIHSHRAVAS"))
                .andExpect(jsonPath("$.status").value("AT_ALTAR"))
                .andExpect(jsonPath("$.raidSpeedPercent").value(20));

        startRaid("{\"units\":{\"GUARDIAN\":9},\"target\":\"ALTAR\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raiderSpeedPercent").value(0))
                .andExpect(jsonPath("$.structures[?(@.type == 'DAIS')]", hasSize(1)))
                .andExpect(jsonPath("$.structures[?(@.type == 'SNARE')]", hasSize(3)))
                .andExpect(jsonPath("$.structures[?(@.type == 'ALTAR')]", hasSize(0)));
        // One party from each side of the map, so every snare has troops on it.
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":0.5,\"y\":8}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":23.5,\"y\":8}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":12,\"y\":15.5}").andExpect(status().isOk());

        clock.advance(Duration.ofMinutes(4));
        mvc.perform(get("/api/raids/current").with(player()))
                .andExpect(jsonPath("$.raid.status").value("FINISHED"))
                .andExpect(jsonPath("$.raid.result.victory").value(true))
                .andExpect(jsonPath("$.raid.result.destructionPercent").value(100));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.status").value("HELD_BY_YOU"));
        mvc.perform(post("/api/raids/current/dismiss").with(player()));

        // Holding the horse, the player's next raid moves a fifth faster.
        armies(2, 0);
        startRaid("{\"units\":{\"GUARDIAN\":2}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raiderSpeedPercent").value(20));
    }

    @Test
    void holdingTheHorseStartsChapterThreeAndThePoisonRisesWithNothingToClaim() throws Exception {
        armies(9, 0);
        horseRises();
        startRaid("{\"units\":{\"GUARDIAN\":9},\"target\":\"ALTAR\"}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":0.5,\"y\":8}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":23.5,\"y\":8}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":12,\"y\":15.5}").andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(4));
        mvc.perform(get("/api/raids/current").with(player())).andExpect(jsonPath("$.raid.result.victory").value(true));
        mvc.perform(post("/api/raids/current/dismiss").with(player()));
        campService.change(PLAYER, (camp, now) -> camp.withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, 60))));

        clock.advance(Duration.ofMinutes(46));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(3))
                .andExpect(jsonPath("$.treasureKey").value("HALAHALA"))
                .andExpect(jsonPath("$.event").value(true))
                .andExpect(jsonPath("$.status").value("NOT_RISEN"))
                .andExpect(jsonPath("$.completed[0].event").value(false))
                .andExpect(jsonPath("$.completed[?(@.treasureKey == 'UCHCHAIHSHRAVAS')]", hasSize(1)));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.limit").value(4500.0));

        // The poison rises at 45%: nobody holds it and there is no altar to raid.
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        List<RisenDoc> risen = new java.util.ArrayList<>(c.risen());
        risen.add(new RisenDoc(Treasure.HALAHALA, clock.instant(), 900, 600, Faction.DEVA));
        doc.setChurn(new ChurnDoc(4500, c.limit(), c.asOf(), c.sides(), risen));
        campaigns.save(doc);
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(3))
                .andExpect(jsonPath("$.status").value("EVENT"))
                .andExpect(jsonPath("$.altarOpen").value(false))
                .andExpect(jsonPath("$.roseAt").exists());
        armies(2, 0);
        startRaid("{\"units\":{\"GUARDIAN\":2},\"target\":\"ALTAR\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALTAR_CLOSED"));
    }

    /** Chapter three, with the poison risen now. */
    private void poisonRises() throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        doc.setChapter(3);
        doc.setChurn(new ChurnDoc(4500, 4500, c.asOf(), c.sides(),
                List.of(new RisenDoc(Treasure.HALAHALA, clock.instant(), 900, 600, Faction.DEVA))));
        campaigns.save(doc);
    }

    @Test
    void thePoisonRisesOnBothCampsAndSpreadsATileEveryFourMinutes() throws Exception {
        poisonRises();
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.status").value("EVENT"))
                .andExpect(jsonPath("$.poison.yourTiles").value(6))
                .andExpect(jsonPath("$.poison.rivalTiles").value(6))
                .andExpect(jsonPath("$.poison.percent").value(0))
                .andExpect(jsonPath("$.poison.goal").value(100))
                .andExpect(jsonPath("$.poison.nextSpreadAt").exists());
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.poisoned.length()").value(6))
                .andExpect(jsonPath("$.camp.poisoned[0].x").value(0));

        clock.advance(Duration.ofMinutes(9));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.poison.yourTiles").value(8))
                .andExpect(jsonPath("$.poison.rivalTiles").value(8));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.poisoned.length()").value(8));
        mvc.perform(get("/api/rival").with(player())).andExpect(status().isOk());
        assertEquals(8, campaigns.findByPlayerId(PLAYER).orElseThrow().getRival().camp().poisoned().size());

        // Nothing new goes on poisoned ground.
        mvc.perform(post("/api/commands").with(player()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"PLACE_BUILDING\",\"payload\":{\"buildingType\":\"WALL\",\"x\":0,\"y\":7}}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("POISONED"));
    }

    @Test
    void aRaidOnThePoisonedRivalCampShowsThePoisonAndWhatItDoesToTroops() throws Exception {
        poisonRises();
        mvc.perform(get("/api/chapter").with(player())).andExpect(jsonPath("$.poison.rivalTiles").value(6));
        armies(2, 0);
        startRaid("{\"units\":{\"GUARDIAN\":2},\"target\":\"CAMP\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.poisoned.length()").value(6))
                .andExpect(jsonPath("$.poisoned[0].x").value(0))
                .andExpect(jsonPath("$.poisonDamagePerSecond").value(3.0));
    }

    @Test
    void fromChapterThreeDurjayaGuardsTheAsuraSabhaWhenYouRaidTheirCamp() throws Exception {
        armies(2, 0);
        startRaid("{\"units\":{\"GUARDIAN\":2},\"target\":\"CAMP\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fighters[?(@.id == 'guard-champion')]", hasSize(0)));
        mvc.perform(post("/api/raids/current/inputs").with(player()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"kind\":\"RETREAT\"}")).andExpect(status().isOk());

        poisonRises();
        armies(2, 0);
        startRaid("{\"units\":{\"GUARDIAN\":2},\"target\":\"CAMP\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.champion.name").value("Vira"))
                .andExpect(jsonPath("$.fighters[?(@.id == 'guard-champion')].name").value("Durjaya"))
                .andExpect(jsonPath("$.fighters[?(@.id == 'guard-champion')].side").value("DEFENDER"))
                .andExpect(jsonPath("$.fighters[?(@.id == 'guard-champion')].maxHp").value(650.0));
    }

    @Test
    void inChapterThreeTheRaidCardSaysDurjayaLedTheRivalsRaid() throws Exception {
        poisonRises();
        // The first read in chapter three sets when the rival's first loot raid falls due.
        mvc.perform(get("/api/chapter").with(player())).andExpect(jsonPath("$.chapter").value(3));
        armies(0, 30);
        clock.advance(Duration.ofMinutes(26));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(3))
                .andExpect(jsonPath("$.defenses[0].held").value(false))
                .andExpect(jsonPath("$.defenses[0].champion").value("Durjaya"))
                .andExpect(jsonPath("$.defenses[0].championFell").value(false));
    }

    /** The player's camp with these stores of grain and tapas from now. */
    private void stores(double grain, double tapas) {
        campService.change(PLAYER, (camp, now) -> {
            Map<Resource, ResourceStock> r = new java.util.EnumMap<>(camp.resources());
            r.put(Resource.GRAIN, new ResourceStock(grain, camp.stock(Resource.GRAIN).ratePerHour(), now));
            r.put(Resource.TAPAS, new ResourceStock(tapas, camp.stock(Resource.TAPAS).ratePerHour(), now));
            return camp.withResources(r);
        });
    }

    private ResultActions offer(int count) throws Exception {
        return mvc.perform(post("/api/chapter/offer").with(player()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"count\":" + count + "}"));
    }

    private ResultActions cleanse(int x, int y) throws Exception {
        return mvc.perform(post("/api/chapter/cleanse").with(player()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"x\":" + x + ",\"y\":" + y + "}"));
    }

    @Test
    void offeringsAndCleansingNeedThePoisonAndArePaidInGrainAndTapas() throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        offer(1).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NO_POISON"));

        poisonRises();
        offer(1).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_ENOUGH_RESOURCES"));
        stores(1_000, 100);
        offer(6).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BAD_COUNT"));
        offer(2).andExpect(status().isOk())
                .andExpect(jsonPath("$.poison.yourOffered").value(2))
                .andExpect(jsonPath("$.poison.percent").value(2))
                .andExpect(jsonPath("$.poison.offering.tapas").value(10))
                .andExpect(jsonPath("$.poison.maxOffering").value(5));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.resources.GRAIN.amount").value(900.0))
                .andExpect(jsonPath("$.camp.resources.TAPAS.amount").value(80.0));

        cleanse(5, 5).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_POISONED"));
        cleanse(0, 7).andExpect(status().isOk()).andExpect(jsonPath("$.poison.yourTiles").value(5));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.poisoned.length()").value(5))
                .andExpect(jsonPath("$.camp.resources.TAPAS.amount").value(65.0));
        // A cleansed tile takes buildings again.
        mvc.perform(post("/api/commands").with(player()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"PLACE_BUILDING\",\"payload\":{\"buildingType\":\"WALL\",\"x\":0,\"y\":7}}"))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void containingThePoisonWinsChapterThreeAndTheBiggerGiverKeepsTheBlessing() throws Exception {
        poisonRises();
        stores(10_000, 1_000);
        for (int i = 0; i < 19; i++) {
            offer(5).andExpect(status().isOk());
        }
        offer(5).andExpect(status().isOk())
                .andExpect(jsonPath("$.poison.percent").value(100))
                .andExpect(jsonPath("$.poison.containedAt").exists())
                .andExpect(jsonPath("$.poison.yourTiles").value(0))
                .andExpect(jsonPath("$.completed[?(@.treasureKey == 'HALAHALA')].event").value(true))
                .andExpect(jsonPath("$.completed[?(@.treasureKey == 'HALAHALA')].yours").value(true))
                .andExpect(jsonPath("$.completed[?(@.treasureKey == 'HALAHALA')].pullBonusPercent").value(15));
        offer(1).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NO_POISON"));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.poisoned.length()").value(0))
                .andExpect(jsonPath("$.camp.treasures", hasItem("HALAHALA")));
        mvc.perform(get("/api/rival").with(player())).andExpect(status().isOk());
        var rival = campaigns.findByPlayerId(PLAYER).orElseThrow().getRival().camp();
        assertTrue(rival.poisoned() == null || rival.poisoned().isEmpty(), "the poison is gone from their camp");
        assertTrue(rival.treasures() == null || !rival.treasures().contains(Treasure.HALAHALA));

        // Chapter four follows: the meter runs on to Airavata at 55%.
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(4))
                .andExpect(jsonPath("$.treasureKey").value("AIRAVATA"))
                .andExpect(jsonPath("$.event").value(false))
                .andExpect(jsonPath("$.status").value("NOT_RISEN"));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.limit").value(5500.0));
    }

    @Test
    void theChapterShowsWhatTheRivalDidWhileThePoisonIsOut() throws Exception {
        poisonRises();
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.poison.events.length()").value(0));
        clock.advance(Duration.ofMinutes(61));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.poison.rivalOffered").value(3))
                .andExpect(jsonPath("$.poison.events[0].kind").value("RIVAL_OFFERED"))
                .andExpect(jsonPath("$.poison.events[0].count").value(3))
                .andExpect(jsonPath("$.poison.events[0].at").exists());
    }

    /** Chapter five, with the Kaustubha gem risen now and the first raid window going to the player. */
    private void gemRises() throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        doc.setChapter(5);
        doc.setChurn(new ChurnDoc(7000, 7500, c.asOf(), c.sides(),
                List.of(new RisenDoc(Treasure.KAUSTUBHA, clock.instant(), 900, 600, Faction.DEVA))));
        campaigns.save(doc);
    }

    @Test
    void inChapterFiveTheGemIsWonAtTheAltarAndLocksToYouWhenTheTreeRises() throws Exception {
        armies(9, 0);
        gemRises();
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(5))
                .andExpect(jsonPath("$.treasureKey").value("KAUSTUBHA"))
                .andExpect(jsonPath("$.status").value("AT_ALTAR"))
                .andExpect(jsonPath("$.altarOpen").value(true))
                .andExpect(jsonPath("$.side.treasureKey").value("KAUSTUBHA"))
                .andExpect(jsonPath("$.side.status").value("AT_ALTAR"))
                .andExpect(jsonPath("$.side.active").value(true))
                .andExpect(jsonPath("$.side.risesAtPercent").value(70))
                .andExpect(jsonPath("$.side.locksWithKey").value("PARIJATA"))
                .andExpect(jsonPath("$.side.locksAtPercent").value(75));

        // The gem floats on its own altar, bound by three seal stones.
        startRaid("{\"units\":{\"GUARDIAN\":9},\"target\":\"ALTAR\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.structures[?(@.type == 'GEM_ALTAR')]", hasSize(1)))
                .andExpect(jsonPath("$.structures[?(@.type == 'SEAL_STONE')]", hasSize(3)))
                .andExpect(jsonPath("$.structures[?(@.type == 'ALTAR')]", hasSize(0)));
        // One party from each side of the map, so every seal has troops on it.
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":0.5,\"y\":8}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":23.5,\"y\":8}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":12,\"y\":15.5}").andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(4));
        mvc.perform(get("/api/raids/current").with(player()))
                .andExpect(jsonPath("$.raid.result.victory").value(true));
        mvc.perform(post("/api/raids/current/dismiss").with(player()));
        // Wearing the gem, Vira's extra blasts cost half and recharge twice as fast.
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.astras.gem").value(true))
                .andExpect(jsonPath("$.astras.tapasPerExtra").value(40))
                .andExpect(jsonPath("$.astras.rechargeSeconds").value(15));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.treasureKey").value("KAUSTUBHA"))
                .andExpect(jsonPath("$.status").value("HELD_BY_YOU"))
                .andExpect(jsonPath("$.holdEndsAt").isEmpty())
                .andExpect(jsonPath("$.side.status").value("HELD_BY_YOU"));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.treasures", hasItem("KAUSTUBHA")));

        // The tree rises at 75%: the gem locks to the player for good, and the tree is fought over next.
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        List<RisenDoc> risen = new java.util.ArrayList<>(c.risen());
        risen.add(new RisenDoc(Treasure.PARIJATA, clock.instant(), 900, 600, Faction.DEVA));
        doc.setChurn(new ChurnDoc(7500, c.limit(), c.asOf(), c.sides(), risen));
        campaigns.save(doc);
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(5))
                .andExpect(jsonPath("$.treasureKey").value("PARIJATA"))
                .andExpect(jsonPath("$.status").value("AT_ALTAR"))
                .andExpect(jsonPath("$.side.status").value("KEPT_BY_YOU"))
                .andExpect(jsonPath("$.side.active").value(false));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.treasures", hasItem("KAUSTUBHA")));

        // The tree grows from its altar inside the asuras' thorn hedge.
        startRaid("{\"units\":{\"GUARDIAN\":3},\"target\":\"ALTAR\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.structures[?(@.type == 'TREE_ALTAR')]", hasSize(1)))
                .andExpect(jsonPath("$.structures[?(@.type == 'THORN_HEDGE')]", hasSize(19)))
                .andExpect(jsonPath("$.structures[?(@.type == 'THORN_GATE')]", hasSize(1)));
    }

    @Test
    void keepingTheParijataTreeStartsChapterSixAndTheMeterRunsOnToTheKalpavriksha() throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        campService.change(PLAYER, (camp, now) -> camp.withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, 60))));
        // Chapter five, both treasures risen: the gem kept by the player, the tree a minute from kept.
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        Instant now = clock.instant();
        doc.setChapter(5);
        doc.setChurn(new ChurnDoc(7500, 7500, c.asOf(), c.sides(), List.of(
                new RisenDoc(Treasure.KAUSTUBHA, now.minus(Duration.ofHours(2)), 900, 600, Faction.DEVA),
                new RisenDoc(Treasure.PARIJATA, now.minus(Duration.ofMinutes(50)), 900, 600, Faction.DEVA))));
        doc.setTreasures(Map.of(
                "KAUSTUBHA", new CampaignDocument.TreasureDoc(now.minus(Duration.ofHours(2)), "PLAYER", true, null,
                        now.minus(Duration.ofHours(1)), null, null, 0, 0, now.minus(Duration.ofMinutes(50)), null),
                "PARIJATA", new CampaignDocument.TreasureDoc(now.minus(Duration.ofMinutes(50)), "PLAYER", true, null,
                        now.minus(Duration.ofMinutes(44)), now.plus(Duration.ofMinutes(1)), now.plus(Duration.ofMinutes(30)),
                        0, 0, null, null)));
        campaigns.save(doc);

        clock.advance(Duration.ofMinutes(2));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(6))
                .andExpect(jsonPath("$.title").value("The wish-granting tree"))
                .andExpect(jsonPath("$.treasureKey").value("KALPAVRIKSHA"))
                .andExpect(jsonPath("$.event").value(false))
                .andExpect(jsonPath("$.status").value("NOT_RISEN"))
                .andExpect(jsonPath("$.completed[?(@.treasureKey == 'PARIJATA')]", hasSize(1)));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.limit").value(9000.0));
    }

    @Test
    void theKalpavrikshaStandsAmongFireBraziersAndItsHolderBuildsFaster() throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        armies(60, 0);
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        doc.setChapter(6);
        doc.setChurn(new ChurnDoc(9000, 9000, c.asOf(), c.sides(),
                List.of(new RisenDoc(Treasure.KALPAVRIKSHA, clock.instant(), 900, 600, Faction.DEVA))));
        campaigns.save(doc);
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.treasureKey").value("KALPAVRIKSHA"))
                .andExpect(jsonPath("$.status").value("AT_ALTAR"));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.buildTimeCutPercent").value(0));

        startRaid("{\"units\":{\"GUARDIAN\":30},\"target\":\"ALTAR\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.structures[?(@.type == 'KALPA_ALTAR')]", hasSize(1)))
                .andExpect(jsonPath("$.structures[?(@.type == 'KALPA_ALTAR')].maxHp").value(1500.0))
                .andExpect(jsonPath("$.structures[?(@.type == 'FIRE_BRAZIER')]", hasSize(4)))
                .andExpect(jsonPath("$.structures[?(@.type == 'STOCKADE')]", hasSize(0)));
        for (int i = 0; i < 10; i++) {
            input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":0.5,\"y\":" + (3 + i) + "}")
                    .andExpect(status().isOk());
        }
        clock.advance(Duration.ofMinutes(4));
        mvc.perform(get("/api/raids/current").with(player()))
                .andExpect(jsonPath("$.raid.result.victory").value(true));
        mvc.perform(post("/api/raids/current/dismiss").with(player()));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.status").value("HELD_BY_YOU"));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.treasures", hasItem("KALPAVRIKSHA")))
                .andExpect(jsonPath("$.camp.buildTimeCutPercent").value(25));
    }

    @Test
    void aWatchtowerWarnsOfTheRivalsNextRaidBeforeItLands() throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        armies(2, 30);
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        Instant raidAt = clock.instant().plus(Duration.ofMinutes(3));
        doc.setChapter(6);
        doc.setNextLootRaidAt(raidAt);
        campaigns.save(doc);
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(6))
                .andExpect(jsonPath("$.raidWarning").doesNotExist());

        campService.change(PLAYER, (camp, now) -> {
            List<Building> buildings = new java.util.ArrayList<>(camp.buildings());
            buildings.add(new Building("tower", BuildingType.WATCHTOWER, 14, 14, 2, null));
            return camp.withBuildings(buildings);
        });
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.raidWarning.kind").value("LOOT"))
                .andExpect(jsonPath("$.raidWarning.at").value(raidAt.toString()))
                .andExpect(jsonPath("$.raidWarning.troops").value(21))
                .andExpect(jsonPath("$.raidWarning.treasure").doesNotExist());
        mvc.perform(get("/api/catalog").with(player()))
                .andExpect(jsonPath("$.buildings[?(@.type == 'WATCHTOWER')].levels[1].warningSeconds").value(240));
    }

    @Test
    void keepingTheKalpavrikshaStartsTheFinaleAndTheMeterRunsToTheAmrita() throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        campService.change(PLAYER, (camp, now) -> camp.withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, 60))));
        // Chapter six, the tree risen and a minute from kept by the player.
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        Instant now = clock.instant();
        doc.setChapter(6);
        doc.setChurn(new ChurnDoc(9000, 9000, c.asOf(), c.sides(), List.of(
                new RisenDoc(Treasure.KALPAVRIKSHA, now.minus(Duration.ofMinutes(50)), 900, 600, Faction.DEVA))));
        doc.setTreasures(Map.of(
                "KALPAVRIKSHA", new CampaignDocument.TreasureDoc(now.minus(Duration.ofMinutes(50)), "PLAYER", true, null,
                        now.minus(Duration.ofMinutes(44)), now.plus(Duration.ofMinutes(1)), now.plus(Duration.ofMinutes(30)),
                        0, 0, null, null)));
        campaigns.save(doc);

        clock.advance(Duration.ofMinutes(2));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(7))
                .andExpect(jsonPath("$.title").value("The amrita"))
                .andExpect(jsonPath("$.treasureKey").value("AMRITA"))
                .andExpect(jsonPath("$.event").value(false))
                .andExpect(jsonPath("$.status").value("NOT_RISEN"))
                .andExpect(jsonPath("$.completed[?(@.treasureKey == 'KALPAVRIKSHA')]", hasSize(1)));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.limit").value(10000.0));
    }

    @Test
    void theFinaleEndsWhenTheCountdownRunsOutWithTheHolderWinning() throws Exception {
        finaleAt("PLAYER");
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(7))
                .andExpect(jsonPath("$.status").value("HELD_BY_YOU"))
                .andExpect(jsonPath("$.countdownEndsAt").isNotEmpty())
                .andExpect(jsonPath("$.outcome").doesNotExist());
        clock.advance(Duration.ofMinutes(2));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(7))
                .andExpect(jsonPath("$.status").value("WON"))
                .andExpect(jsonPath("$.outcome").value("WON"))
                .andExpect(jsonPath("$.completed[?(@.treasureKey == 'AMRITA' && @.yours == true)]", hasSize(1)));
    }

    @Test
    void theRivalHoldingTheAmritaWhenTheCountdownEndsLosesTheCampaign() throws Exception {
        finaleAt("RIVAL");
        clock.advance(Duration.ofMinutes(2));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.chapter").value(7))
                .andExpect(jsonPath("$.outcome").value("LOST"))
                .andExpect(jsonPath("$.completed[?(@.treasureKey == 'AMRITA' && @.yours == false)]", hasSize(1)));
    }

    @Test
    void svarbhanuWalksOffWithTheAmritaWhenThereIsNoWatchtower() throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        Instant now = clock.instant();
        Instant rose = now.minus(Duration.ofMinutes(50));
        doc.setChapter(7);
        doc.setChurn(new ChurnDoc(10000, 10000, c.asOf(), c.sides(), List.of(
                new RisenDoc(Treasure.AMRITA, rose, 900, 600, Faction.DEVA))));
        // Held since 40 minutes ago; the next raid not due for a while. Svarbhanu was due 5 minutes ago.
        doc.setTreasures(Map.of(
                "AMRITA", new CampaignDocument.TreasureDoc(rose, "PLAYER", true, rose.plus(Duration.ofMinutes(15)),
                        now.minus(Duration.ofMinutes(40)), rose.plus(Duration.ofMinutes(60)),
                        now.plus(Duration.ofMinutes(30)), 0, 0, null, null)));
        campaigns.save(doc);

        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.status").value("HELD_BY_RIVAL"))
                .andExpect(jsonPath("$.svarbhanu.status").value("MISSED"))
                .andExpect(jsonPath("$.svarbhanu.needLevel").value(2))
                .andExpect(jsonPath("$.svarbhanu.towerLevel").value(0));
        CampaignDocument after = campaigns.findByPlayerId(PLAYER).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("MISSED", after.getTreasures().get("AMRITA").finale().disguise());
    }

    @Test
    void callingMohiniSpellbindsHalfTheRivalsTroopsAndDurjayaForARaidOnTheirCamp() throws Exception {
        finaleAt("RIVAL");
        armies(10, 8);
        stores(1_000, 300);
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.mohini.canCall").value(true))
                .andExpect(jsonPath("$.mohini.tapas").value(100));
        mvc.perform(post("/api/chapter/mohini").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mohini.canCall").value(false))
                .andExpect(jsonPath("$.mohini.spellOn").value(true))
                .andExpect(jsonPath("$.mohini.calledAt").isNotEmpty());
        mvc.perform(post("/api/chapter/mohini").with(player()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MOHINI_USED"));
        startRaid("{\"units\":{\"GUARDIAN\":6}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spellbound").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.fighters[?(@.id == 'guard-champion')]", hasSize(0)));
    }

    @Test
    void mohiniCanOnlyBeCalledWhileTheAsurasHoldTheAmrita() throws Exception {
        finaleAt("PLAYER");
        stores(1_000, 300);
        mvc.perform(post("/api/chapter/mohini").with(player()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_MOHINI"));
    }

    @Test
    void theWonFinaleShowsHowTheCampaignWentAndANewCampaignStartsAfresh() throws Exception {
        finaleAt("PLAYER");
        stores(5_000, 300);
        clock.advance(Duration.ofMinutes(2));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.outcome").value("WON"))
                .andExpect(jsonPath("$.summary.outcome").value("WON"))
                .andExpect(jsonPath("$.summary.difficulty").value("NORMAL"))
                .andExpect(jsonPath("$.summary.svarbhanu").value("CAUGHT"))
                .andExpect(jsonPath("$.summary.endedAt").isNotEmpty())
                .andExpect(jsonPath("$.summary.raidsWon").value(0));
        mvc.perform(post("/api/campaign/new").with(player()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"difficulty\":\"HARD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chapter").value(1))
                .andExpect(jsonPath("$.status").value("NOT_RISEN"))
                .andExpect(jsonPath("$.summary").doesNotExist())
                .andExpect(jsonPath("$.completed", hasSize(0)));
        mvc.perform(get("/api/rival").with(player()))
                .andExpect(jsonPath("$.difficulty").value("HARD"));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.progress").value(0.0));
        String json = mvc.perform(get("/api/state").with(player())).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(
                JsonPath.<Number>read(json, "$.camp.resources.GRAIN.amount").doubleValue() < 5_000);
        org.junit.jupiter.api.Assertions.assertEquals(clock.instant(),
                campaigns.findByPlayerId(PLAYER).orElseThrow().getCreatedAt());
    }

    @Test
    void afterTheAsurasWinTheFinaleItCanBeTriedAgainFromNinetyPercent() throws Exception {
        finaleAt("RIVAL");
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        List<RisenDoc> risen = new java.util.ArrayList<>();
        risen.add(new RisenDoc(Treasure.KALPAVRIKSHA, clock.instant().minus(Duration.ofHours(2)), 900, 600, Faction.DEVA));
        risen.addAll(c.risen());
        doc.setChurn(new ChurnDoc(c.progress(), c.limit(), c.asOf(), c.sides(), risen));
        campaigns.save(doc);
        mvc.perform(post("/api/chapter/retry").with(player()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_RETRY"));
        mvc.perform(post("/api/campaign/new").with(player()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"difficulty\":\"EASY\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FINALE_NOT_OVER"));
        clock.advance(Duration.ofMinutes(2));
        mvc.perform(get("/api/chapter").with(player()))
                .andExpect(jsonPath("$.summary.outcome").value("LOST"));
        mvc.perform(post("/api/chapter/retry").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chapter").value(7))
                .andExpect(jsonPath("$.status").value("NOT_RISEN"))
                .andExpect(jsonPath("$.outcome").doesNotExist())
                .andExpect(jsonPath("$.countdownEndsAt").doesNotExist())
                .andExpect(jsonPath("$.mohini.canCall").value(false))
                .andExpect(jsonPath("$.svarbhanu.status").value("NOT_YET"));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.progress").value(9000.0));
    }

    /** The finale with the amrita risen 59 minutes ago, held by {@code holder}: a minute of countdown left. */
    private void finaleAt(String holder) throws Exception {
        mvc.perform(get("/api/chapter").with(player())).andExpect(status().isOk());
        CampaignDocument doc = campaigns.findByPlayerId(PLAYER).orElseThrow();
        ChurnDoc c = doc.getChurn();
        Instant now = clock.instant();
        Instant rose = now.minus(Duration.ofMinutes(59));
        doc.setChapter(7);
        doc.setChurn(new ChurnDoc(10000, 10000, c.asOf(), c.sides(), List.of(
                new RisenDoc(Treasure.AMRITA, rose, 900, 600, Faction.DEVA))));
        boolean player = holder.equals("PLAYER");
        doc.setTreasures(Map.of(
                "AMRITA", new CampaignDocument.TreasureDoc(rose, holder, true, rose.plus(Duration.ofMinutes(15)),
                        now.minus(Duration.ofMinutes(50)), player ? rose.plus(Duration.ofMinutes(60)) : null,
                        player ? now.plus(Duration.ofMinutes(30)) : null, 0, 0, null,
                        // Svarbhanu already came and was caught, so only the countdown is left.
                        player ? new CampaignDocument.FinaleDoc("CAUGHT", rose.plus(Duration.ofMinutes(45)), null) : null)));
        campaigns.save(doc);
    }

    private void dropSix() throws Exception {
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":0.5,\"y\":8}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":0.5,\"y\":10}").andExpect(status().isOk());
    }

    private double grainRate() throws Exception {
        String json = mvc.perform(get("/api/state").with(player())).andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(json, "$.camp.resources.GRAIN.ratePerHour").doubleValue();
    }

    private ResultActions startRaid(String body) throws Exception {
        return mvc.perform(post("/api/raids").with(player()).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions input(String body) throws Exception {
        return mvc.perform(post("/api/raids/current/inputs").with(player())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static RequestPostProcessor player() {
        return jwt().jwt(token -> token.subject(PLAYER));
    }
}
