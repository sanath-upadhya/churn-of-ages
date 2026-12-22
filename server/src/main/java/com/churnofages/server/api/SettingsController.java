package com.churnofages.server.api;

import com.churnofages.server.settings.ArtStyles;
import com.churnofages.server.settings.PlayerSettingsDocument;
import com.churnofages.server.settings.PlayerSettingsRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;

/**
 * The player's own settings, which follow them to any computer they sign in on.
 * <pre>
 * GET /api/settings             -> { "artStyle": "pattachitra" }
 * PUT /api/settings { "artStyle": "warli" } -> the settings as saved
 * </pre>
 * Signed in; the token's subject is the player. A player who never chose gets the defaults.
 */
@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    public record SettingsView(String artStyle) {
    }

    private final PlayerSettingsRepository settings;
    private final Clock clock;

    public SettingsController(PlayerSettingsRepository settings, Clock clock) {
        this.settings = settings;
        this.clock = clock;
    }

    @GetMapping
    public SettingsView get(Authentication signedIn) {
        return settings.findById(signedIn.getName())
                .map(s -> new SettingsView(ArtStyles.isKnown(s.getArtStyle()) ? s.getArtStyle() : ArtStyles.DEFAULT))
                .orElse(new SettingsView(ArtStyles.DEFAULT));
    }

    @PutMapping
    public SettingsView put(Authentication signedIn, @RequestBody SettingsView change) {
        if (change == null || !ArtStyles.isKnown(change.artStyle())) {
            throw new BadRequest("Unknown art style. Choose one of " + String.join(", ", ArtStyles.ALL) + ".");
        }
        settings.save(new PlayerSettingsDocument(signedIn.getName(), change.artStyle(), clock.instant()));
        return new SettingsView(change.artStyle());
    }
}
