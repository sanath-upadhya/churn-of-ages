package com.churnofages.server.api;

import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.model.Faction;
import com.churnofages.server.api.Views.BuildingSpecView;
import com.churnofages.server.api.Views.CampView;
import com.churnofages.server.api.Views.CatalogView;
import com.churnofages.server.api.Views.EventView;
import com.churnofages.server.api.Views.StateView;
import com.churnofages.server.api.Views.TrainingCatalogView;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.camp.CampService.Snapshot;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The command API. The browser reads state and sends commands; the server decides every
 * outcome. Each call is signed in (SecurityConfig), and the signed-in account's id (the
 * token's subject) is the player whose camp it reads or changes.
 */
@RestController
@RequestMapping("/api")
public class GameController {

    private final CampService campService;
    private final BuildingCatalog catalog;
    private final UnitCatalog unitCatalog;

    public GameController(CampService campService, BuildingCatalog catalog, UnitCatalog unitCatalog) {
        this.campService = campService;
        this.catalog = catalog;
        this.unitCatalog = unitCatalog;
    }

    /** The player's camp, settled to now. */
    @GetMapping("/state")
    public StateView state(Authentication player) {
        return view(campService.state(player.getName()));
    }

    @PostMapping("/commands")
    public StateView command(Authentication player, @RequestBody CommandRequest request) {
        return view(campService.execute(player.getName(), request.toCommand()));
    }

    /**
     * Building costs, timers and limits, so the browser can show them without copying the rules.
     * Players are devas in the first playable version, so only deva units are listed.
     */
    @GetMapping("/catalog")
    public CatalogView catalog() {
        return new CatalogView(catalog.all().stream().map(BuildingSpecView::of).toList(),
                TrainingCatalogView.of(unitCatalog, Faction.DEVA),
                Views.ForgeCatalogView.of(com.churnofages.rules.catalog.ForgeCatalog.standard()));
    }

    private StateView view(Snapshot snapshot) {
        var camp = snapshot.result().camp();
        return new StateView(
                snapshot.serverTime(),
                CampView.of(camp, campService.storageCap(camp), campService.tapasCap(camp), campService.trainingStatus(camp)),
                snapshot.result().events().stream().map(EventView::of).toList());
    }
}
