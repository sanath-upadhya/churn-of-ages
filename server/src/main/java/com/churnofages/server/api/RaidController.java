package com.churnofages.server.api;

import com.churnofages.rules.Rules;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidInput;
import com.churnofages.server.api.RaidViews.CurrentRaidView;
import com.churnofages.server.api.RaidViews.RaidView;
import com.churnofages.server.raid.RaidDocument.Target;
import com.churnofages.server.raid.RaidService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.LongFunction;

/**
 * Live raids on the computer-run rival. The browser polls the running raid and sends the
 * player's actions; the server steps the battle on its own clock and decides every hit.
 * <pre>
 * GET  /api/raids/current
 * POST /api/raids                  { "units": { "GUARDIAN": 4, "SKY_ARCHER": 2 }, "target": "CAMP" }
 *                                  (target CAMP, the default, or ALTAR while the shore altar is open to you)
 * POST /api/raids/current/inputs   { "kind": "DROP_TROOPS", "unit": "GUARDIAN", "count": 3, "x": 0.5, "y": 8 }
 *                                  { "kind": "DROP_CHAMPION", "x": 0.5, "y": 8 }
 *                                  { "kind": "FIRE_ASTRA", "x": 12, "y": 8 }
 *                                  { "kind": "RETREAT" }
 * POST /api/raids/current/dismiss  (after the result has been seen)
 * </pre>
 * Each call is signed in, and the token's subject is the raiding player.
 */
@RestController
@RequestMapping("/api/raids")
public class RaidController {

    private final RaidService raidService;
    private final Rules rules;
    private final Clock clock;

    public RaidController(RaidService raidService, Rules rules, Clock clock) {
        this.raidService = raidService;
        this.rules = rules;
        this.clock = clock;
    }

    public record StartRaidRequest(Map<String, Integer> units, String target) {
    }

    public record RaidInputRequest(String kind, String unit, Integer count, Double x, Double y) {
    }

    @GetMapping("/current")
    public CurrentRaidView current(Authentication signedIn) {
        return raidService.current(signedIn.getName(), state -> new CurrentRaidView(state.serverTime(), RaidView.of(state, rules)))
                .orElseGet(() -> new CurrentRaidView(clock.instant(), null));
    }

    @PostMapping
    public RaidView start(Authentication signedIn, @RequestBody StartRaidRequest request) {
        if (request.units() == null) {
            throw new BadRequest("A raid needs units");
        }
        Map<UnitType, Integer> units = new EnumMap<>(UnitType.class);
        request.units().forEach((name, count) -> units.put(unitType(name), count == null ? 0 : count));
        Target target;
        try {
            target = request.target() == null ? Target.CAMP : Target.valueOf(request.target());
        } catch (IllegalArgumentException e) {
            throw new BadRequest("Unknown raid target " + request.target());
        }
        return raidService.start(signedIn.getName(), units, target, state -> RaidView.of(state, rules));
    }

    @PostMapping("/current/inputs")
    public RaidView input(Authentication signedIn, @RequestBody RaidInputRequest request) {
        if (request.kind() == null) {
            throw new BadRequest("An input needs a kind");
        }
        LongFunction<RaidInput> input = switch (request.kind()) {
            case "DROP_TROOPS" -> {
                UnitType unit = unitType(request.unit());
                int count = request.count() == null ? 1 : request.count();
                double x = coordinate(request.x(), "x");
                double y = coordinate(request.y(), "y");
                yield tick -> new RaidInput.DropTroops(tick, unit, count, x, y);
            }
            case "DROP_CHAMPION" -> {
                double x = coordinate(request.x(), "x");
                double y = coordinate(request.y(), "y");
                yield tick -> new RaidInput.DropChampion(tick, x, y);
            }
            case "FIRE_ASTRA" -> {
                double x = coordinate(request.x(), "x");
                double y = coordinate(request.y(), "y");
                yield tick -> new RaidInput.FireAstra(tick, x, y);
            }
            case "RETREAT" -> RaidInput.Retreat::new;
            default -> throw new BadRequest("Unknown input kind " + request.kind());
        };
        return raidService.input(signedIn.getName(), input, state -> RaidView.of(state, rules));
    }

    @PostMapping("/current/dismiss")
    public CurrentRaidView dismiss(Authentication signedIn) {
        raidService.dismiss(signedIn.getName());
        return current(signedIn);
    }

    private static UnitType unitType(String name) {
        if (name == null) {
            throw new BadRequest("Name a unit type");
        }
        try {
            return UnitType.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new BadRequest("Unknown unit type " + name);
        }
    }

    private static double coordinate(Double v, String name) {
        if (v == null || v.isNaN() || v.isInfinite()) {
            throw new BadRequest("A drop needs " + name);
        }
        return v;
    }
}
