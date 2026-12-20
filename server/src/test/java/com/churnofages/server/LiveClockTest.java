package com.churnofages.server;

import com.churnofages.server.camp.CampRepository;
import com.churnofages.server.churn.CampaignRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.stomp.StompSession;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The server's clock for connected players: their camp, meter, rival and chapter are pushed when
 * something falls due, without the browser asking. Skipped without Docker.
 */
class LiveClockTest extends LiveSocketTestSupport {

    @Autowired
    private CampRepository camps;

    @Autowired
    private CampaignRepository campaigns;

    @BeforeEach
    void clearGame() {
        camps.deleteAll();
        campaigns.deleteAll();
    }

    @Test
    void aConnectedPlayerGetsTheirStateWithoutAsking() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        StompSession session = connect(token).get(5, TimeUnit.SECONDS);
        BlockingQueue<String> churn = new LinkedBlockingQueue<>();
        BlockingQueue<String> rival = new LinkedBlockingQueue<>();
        BlockingQueue<String> chapter = new LinkedBlockingQueue<>();
        follow(session, "/user/queue/churn", churn);
        follow(session, "/user/queue/rival", rival);
        follow(session, "/user/queue/chapter", chapter);

        // Within the safety sweep, poked forward so the test needn't wait a minute.
        clock.advance(Duration.ofSeconds(61));

        assertThat(await(churn, json -> JsonPath.read(json, "$.state.camp.buildings[0].type").equals("SABHA")))
                .contains("\"churn\"");
        assertThat(await(rival, json -> JsonPath.read(json, "$.nextTurnAt") != null)).contains("nextTurnAt");
        assertThat(await(chapter, json -> JsonPath.<Integer>read(json, "$.chapter") == 1)).contains("treasure");
    }

    @Test
    void aBuildIsPushedWhenItStartsAndWhenItFinishes() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        StompSession session = connect(token).get(5, TimeUnit.SECONDS);
        BlockingQueue<String> churn = new LinkedBlockingQueue<>();
        follow(session, "/user/queue/churn", churn);
        await(churn, json -> true);

        String placed = mvc.perform(post("/api/commands").header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"type\":\"PLACE_BUILDING\",\"payload\":{\"buildingType\":\"FIELDS\",\"x\":2,\"y\":2}}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Instant finishes = Instant.parse(JsonPath.read(placed, "$.camp.buildings[1].upgradeFinishesAt"));
        await(churn, json -> JsonPath.<Integer>read(json, "$.state.camp.buildings.length()") == 2);

        clock.set(finishes.plusMillis(1));

        String done = await(churn, json -> JsonPath.read(json, "$.state.camp.buildings[1].level").equals(1)
                && JsonPath.read(json, "$.state.camp.buildings[1].upgradeFinishesAt") == null);
        assertThat(done).contains("FIELDS");
    }

    /** The first message that passes {@code test}, within 5 seconds. */
    private static String await(BlockingQueue<String> queue, Predicate<String> test) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        String last = null;
        while (System.nanoTime() < deadline) {
            String json = queue.poll(100, TimeUnit.MILLISECONDS);
            if (json != null && test.test(json)) {
                return json;
            }
            last = json == null ? last : json;
        }
        throw new AssertionError("Nothing like that was pushed; last was " + last);
    }
}
