package com.churnofages.server.api;

import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.server.api.Views.BuildingSpecView;
import com.churnofages.server.api.Views.CampView;
import com.churnofages.server.api.Views.CatalogView;
import com.churnofages.server.api.Views.EventView;
import com.churnofages.server.api.Views.StateView;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.camp.CampService.Snapshot;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The command API. The browser reads state and sends commands; the server decides every
 * outcome.
 */
@RestController
@RequestMapping("/api")
public class GameController {

    private final CampService campService;
    private final BuildingCatalog catalog;

    public GameController(CampService campService, BuildingCatalog catalog) {
        this.campService = campService;
        this.catalog = catalog;
    }

    /** The player's camp, settled to now. */
    @GetMapping("/state")
    public StateView state(@RequestHeader(value = PlayerIds.HEADER, required = false) String playerId) {
        return view(campService.state(PlayerIds.require(playerId)));
    }

    @PostMapping("/commands")
    public StateView command(@RequestHeader(value = PlayerIds.HEADER, required = false) String playerId,
                             @RequestBody CommandRequest request) {
        return view(campService.execute(PlayerIds.require(playerId), request.toCommand()));
    }

    /** Building costs, timers and limits, so the browser can show them without copying the rules. */
    @GetMapping("/catalog")
    public CatalogView catalog() {
        return new CatalogView(catalog.all().stream().map(BuildingSpecView::of).toList());
    }

    private StateView view(Snapshot snapshot) {
        var camp = snapshot.result().camp();
        return new StateView(
                snapshot.serverTime(),
                CampView.of(camp, campService.storageCap(camp)),
                snapshot.result().events().stream().map(EventView::of).toList());
    }
}
