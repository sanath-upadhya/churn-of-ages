package com.churnofages.server.api;

import com.churnofages.rules.Rules;
import com.churnofages.server.api.RivalViews.RivalView;
import com.churnofages.server.churn.ChurnService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The computer-run asura rival, read-only. The rival plays on the server's clock; reading
 * it (like reading the churn meter) first runs every turn it was due since the last visit.
 * <pre>
 * GET /api/rival
 * </pre>
 * Signed in; the token's subject is the player whose rival this is.
 */
@RestController
@RequestMapping("/api/rival")
public class RivalController {

    private final ChurnService churnService;
    private final Rules rules;

    public RivalController(ChurnService churnService, Rules rules) {
        this.churnService = churnService;
        this.rules = rules;
    }

    @GetMapping
    public RivalView state(Authentication signedIn) {
        var snapshot = churnService.state(signedIn.getName());
        return RivalView.of(snapshot.rival(), snapshot.result().churn(), rules, snapshot.serverTime());
    }
}
