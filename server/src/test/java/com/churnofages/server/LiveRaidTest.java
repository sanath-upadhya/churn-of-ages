package com.churnofages.server;

import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.UnitType;
import com.churnofages.server.camp.CampRepository;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.churn.CampaignRepository;
import com.churnofages.server.churn.ChurnService;
import com.churnofages.server.raid.RaidDocument;
import com.churnofages.server.raid.RaidRepository;
import com.churnofages.server.raid.RaidService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Raids stepped and pushed by the server over the live socket: frames arrive in order and end
 * with the same result the raid's record gives, and a raid finishes on time with no tab open,
 * also after a restart. Skipped without Docker.
 */
class LiveRaidTest extends LiveSocketTestSupport {

    @Autowired
    private CampRepository camps;

    @Autowired
    private CampaignRepository campaigns;

    @Autowired
    private RaidRepository raids;

    @Autowired
    private CampService campService;

    @Autowired
    private ChurnService churnService;

    @Autowired
    private RaidService raidService;

    @BeforeEach
    void clearGame() {
        camps.deleteAll();
        campaigns.deleteAll();
        raids.deleteAll();
        raidService.forgetAll();
    }

    @Test
    void framesArriveInTickOrderAndEndWithTheRecordsResult() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        readyForARaid(idOf(token), 6);
        BlockingQueue<String> frames = new LinkedBlockingQueue<>();
        follow(connect(token).get(5, TimeUnit.SECONDS), "/user/queue/raid", frames);

        startAndDrop(token);
        String last = null;
        List<Integer> ticks = new ArrayList<>();
        for (int second = 10; second <= 240 && !isFinished(last); second += 10) {
            clock.advance(Duration.ofSeconds(10));
            last = awaitFrameAtOrAfter(frames, ticks, Math.min(1800, second * 10));
        }

        assertThat(isFinished(last)).as("a finished frame arrived").isTrue();
        assertThat(ticks).isSorted();
        String fromRecord = mvc.perform(get("/api/raids/current").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<Object>read(last, "$.raid.result"))
                .isEqualTo(JsonPath.read(fromRecord, "$.raid.result"));
        assertThat(JsonPath.<Object>read(last, "$.raid.fighters"))
                .isEqualTo(JsonPath.read(fromRecord, "$.raid.fighters"));
    }

    @Test
    void aRaidFinishesOnTimeWithNoTabOpen() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        readyForARaid(idOf(token), 6);
        startAndDrop(token);

        clock.advance(Duration.ofMinutes(4));

        awaitFinishedOnRecord();
    }

    @Test
    void runningRaidsArePickedUpAfterARestart() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        readyForARaid(idOf(token), 6);
        startAndDrop(token);

        raidService.forgetAll();
        raidService.resumeRunningRaids();
        clock.advance(Duration.ofMinutes(4));

        awaitFinishedOnRecord();
    }

    private void readyForARaid(String playerId, int guardians) {
        campService.change(playerId, (camp, now) -> camp.withArmy(
                camp.army().withUnits(Map.of(UnitType.GUARDIAN, guardians))));
        churnService.changeRivalCamp(playerId, (camp, now) -> camp
                .withBuildings(camp.buildings().stream().filter(b -> b.type() == BuildingType.SABHA).toList())
                .withArmy(Army.EMPTY));
    }

    private void startAndDrop(String token) throws Exception {
        mvc.perform(post("/api/raids").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content("{\"units\":{\"GUARDIAN\":6}}"))
                .andExpect(status().isOk());
        for (int y : new int[]{8, 9}) {
            mvc.perform(post("/api/raids/current/inputs").header("Authorization", "Bearer " + token)
                            .contentType("application/json")
                            .content("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":0.5,\"y\":%d}"
                                    .formatted(y)))
                    .andExpect(status().isOk());
        }
    }

    /** Waits for a frame at least at {@code tick} (earlier frames may still be on their way). */
    private static String awaitFrameAtOrAfter(BlockingQueue<String> frames, List<Integer> ticks, int tick)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            String frame = frames.poll(100, TimeUnit.MILLISECONDS);
            if (frame == null) {
                continue;
            }
            int at = JsonPath.read(frame, "$.raid.tick");
            ticks.add(at);
            if (at >= tick || isFinished(frame)) {
                return frame;
            }
        }
        throw new AssertionError("No frame reached tick " + tick);
    }

    private static boolean isFinished(String frame) {
        return frame != null && "FINISHED".equals(JsonPath.read(frame, "$.raid.status"));
    }

    private void awaitFinishedOnRecord() throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            List<RaidDocument> all = raids.findAll();
            if (!all.isEmpty() && all.stream().allMatch(r -> r.getStatus() == RaidDocument.Status.FINISHED)) {
                assertThat(all.getFirst().getResult()).isNotNull();
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("The raid didn't finish by itself");
    }
}
