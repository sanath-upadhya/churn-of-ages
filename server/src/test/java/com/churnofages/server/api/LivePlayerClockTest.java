package com.churnofages.server.api;

import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Faction;
import com.churnofages.server.api.ChurnViews.ChurnView;
import com.churnofages.server.api.ChurnViews.SideView;
import com.churnofages.server.api.ChurnViews.TreasureView;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** When the server expects the meter to reach the next treasure, so it can push the moment it rises. */
class LivePlayerClockTest {

    private static final Instant T0 = Instant.parse("2026-12-20T00:00:00Z");

    @Test
    void oneShiftReachesTheTreasureAtTheRightMoment() {
        // 1,000 points, 600 an hour: the 1,500-point treasure is 50 minutes away.
        ChurnView churn = churn(1_000, side(600, T0.plusSeconds(3_600)), side(0, null));
        assertThat(LivePlayerClock.treasureRisesAt(churn, T0)).isEqualTo(T0.plusSeconds(3_000));
    }

    @Test
    void bothSidesPullTogetherUntilTheShorterShiftEnds() {
        // 300 + 300 an hour for 30 minutes (300 points), then 300 an hour for the last 200 points: 40 more minutes.
        ChurnView churn = churn(1_000, side(300, T0.plusSeconds(1_800)), side(300, T0.plusSeconds(7_200)));
        assertThat(LivePlayerClock.treasureRisesAt(churn, T0)).isEqualTo(T0.plusSeconds(1_800 + 2_400));
    }

    @Test
    void shiftsThatEndShortOfTheTreasureNeverReachIt() {
        ChurnView churn = churn(1_000, side(100, T0.plusSeconds(3_600)), side(0, null));
        assertThat(LivePlayerClock.treasureRisesAt(churn, T0)).isNull();
    }

    @Test
    void nobodyPullingMeansNothingIsDue() {
        assertThat(LivePlayerClock.treasureRisesAt(churn(1_000, side(0, null), side(0, null)), T0)).isNull();
    }

    private static SideView side(double perHour, Instant endsAt) {
        return new SideView(endsAt == null ? null : 3, perHour, endsAt == null ? null : T0, endsAt, 0, 0);
    }

    private static ChurnView churn(double progress, SideView deva, SideView asura) {
        List<TreasureView> treasures = List.of(
                new TreasureView(Treasure.KAMADHENU, "Kamadhenu", 1_500, false, null, null, null, null),
                new TreasureView(Treasure.UCHCHAIHSHRAVAS, "Uchchaihshravas", 3_000, false, null, null, null, null));
        return new ChurnView(Faction.DEVA, progress, 3_000, 10_000, T0,
                Map.of(Faction.DEVA, deva, Faction.ASURA, asura), treasures, null, List.of());
    }
}
