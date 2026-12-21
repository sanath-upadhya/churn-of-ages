package com.churnofages.server.api;

import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.server.api.ChurnViews.ChurnStateView;
import com.churnofages.server.api.Views.CampView;
import com.churnofages.server.api.Views.EventView;
import com.churnofages.server.api.Views.StateView;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.churn.ChurnService;
import com.churnofages.server.churn.ChurnService.ChurnSnapshot;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The rope post and the churn meter. Like the camp API, the browser reads state and sends
 * commands, and the server works out every pull.
 * <pre>
 * GET  /api/churn
 * POST /api/churn/commands  { "type": "START_SHIFT", "payload": { "workers": 3 } }
 *                           { "type": "RECALL_WORKERS" }
 * </pre>
 * Every response carries the meter and the player's camp, since a shift's grain comes out
 * of the camp. Each call is signed in, and the token's subject is the player.
 */
@RestController
@RequestMapping("/api/churn")
public class ChurnController {

    private final ChurnService churnService;
    private final CampService campService;

    public ChurnController(ChurnService churnService, CampService campService) {
        this.churnService = churnService;
        this.campService = campService;
    }

    @GetMapping
    public ChurnStateView state(Authentication signedIn) {
        return view(churnService.state(signedIn.getName()));
    }

    @PostMapping("/commands")
    public ChurnStateView command(Authentication signedIn, @RequestBody ChurnCommandRequest request) {
        String player = signedIn.getName();
        if (request.type() == null) {
            throw new BadRequest("A command needs a type");
        }
        ChurnSnapshot snapshot = switch (request.type()) {
            case "START_SHIFT" -> {
                if (request.payload() == null || request.payload().workers() == null) {
                    throw new BadRequest("START_SHIFT needs workers");
                }
                yield churnService.startShift(player, request.payload().workers());
            }
            case "RECALL_WORKERS" -> churnService.recallWorkers(player);
            default -> throw new BadRequest("Unknown command type " + request.type());
        };
        return view(snapshot);
    }

    private ChurnStateView view(ChurnSnapshot snapshot) {
        return view(snapshot, churnService, campService);
    }

    /** The meter and the camp as one view; also what the live socket pushes (LivePlayerClock). */
    static ChurnStateView view(ChurnSnapshot snapshot, ChurnService churnService, CampService campService) {
        ChurnRules rules = churnService.rules();
        var camp = snapshot.camp().result().camp();
        StateView state = new StateView(
                snapshot.serverTime(),
                CampView.of(camp, campService.storageCap(camp), campService.tapasCap(camp), campService.trainingStatus(camp)),
                snapshot.camp().result().events().stream().map(EventView::of).toList());
        return new ChurnStateView(snapshot.serverTime(),
                ChurnViews.ChurnView.of(snapshot.result(), camp, rules, snapshot.serverTime()), state);
    }

    /** Body of POST /api/churn/commands. */
    public record ChurnCommandRequest(String type, Payload payload) {
        public record Payload(Integer workers) {
        }
    }
}
