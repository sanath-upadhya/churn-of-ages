package com.churnofages.server;

import com.churnofages.server.settings.PlayerSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A player's settings through the API, against a real MongoDB in Docker. Skipped without Docker. */
@SpringBootTest(properties = "auth.jwt-secret=test-secret-test-secret-test-secret-0123")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import(GameApiTest.Config.class)
class SettingsApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PlayerSettingsRepository settings;

    @BeforeEach
    void reset() {
        settings.deleteAll();
    }

    @Test
    void aNewPlayerSeesPattachitra() throws Exception {
        mvc.perform(get("/api/settings").with(player("test-player-0101")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artStyle").value("pattachitra"));
    }

    @Test
    void theChosenStyleIsSavedForThatPlayerOnly() throws Exception {
        mvc.perform(put("/api/settings").with(player("test-player-0102")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"artStyle\":\"warli\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artStyle").value("warli"));

        mvc.perform(get("/api/settings").with(player("test-player-0102")))
                .andExpect(jsonPath("$.artStyle").value("warli"));
        mvc.perform(get("/api/settings").with(player("test-player-0103")))
                .andExpect(jsonPath("$.artStyle").value("pattachitra"));
    }

    @Test
    void comicAndThangkaCanBeSavedBeforeTheirArtIsIn() throws Exception {
        for (String style : new String[] {"comic", "thangka"}) {
            mvc.perform(put("/api/settings").with(player("test-player-0105")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"artStyle\":\"" + style + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.artStyle").value(style));

            mvc.perform(get("/api/settings").with(player("test-player-0105")))
                    .andExpect(jsonPath("$.artStyle").value(style));
        }
    }

    @Test
    void anUnknownStyleIsRefusedAndNothingChanges() throws Exception {
        mvc.perform(put("/api/settings").with(player("test-player-0104")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"artStyle\":\"cubist\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

        mvc.perform(get("/api/settings").with(player("test-player-0104")))
                .andExpect(jsonPath("$.artStyle").value("pattachitra"));
    }

    @Test
    void settingsNeedASignIn() throws Exception {
        mvc.perform(get("/api/settings")).andExpect(status().isUnauthorized());
    }

    private static RequestPostProcessor player(String id) {
        return jwt().jwt(j -> j.subject(id));
    }
}
