package io.salad109.conjunctiondetector.conjunction.internal;

import io.salad109.conjunctiondetector.conjunction.internal.ScanService.RefinedEvent;
import io.salad109.conjunctiondetector.satellite.SatelliteScanInfo;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MergeFormationsTest {

    private static final OffsetDateTime START = OffsetDateTime.parse("2026-01-01T00:00:00Z");
    private final ScanService scanService = new ScanService(null);

    private static RefinedEvent event(int noradA, int noradB, int hour, double distanceKm, double velocityMS) {
        SatelliteScanInfo a = new SatelliteScanInfo(noradA, "", "", START, "PAYLOAD");
        SatelliteScanInfo b = new SatelliteScanInfo(noradB, "", "", START, "PAYLOAD");
        return new RefinedEvent(new SatelliteScanInfoPair(a, b), distanceKm, START.plusHours(hour), velocityMS,
                null, null, null, null);
    }

    @Test
    void formationKeepsOnlyItsClosestEvent() {
        RefinedEvent closest = event(100, 200, 7, 1.0, 2.0);

        assertThat(scanService.mergeFormations(List.of(
                event(100, 200, 1, 3.0, 2.0), closest, event(100, 200, 13, 2.0, 2.0))))
                .containsExactly(closest);
    }

    @Test
    void modulesDockedToOneStationStaySeparate() {
        RefinedEvent unity = event(100, 200, 1, 0.0, 0.0);
        RefinedEvent destiny = event(100, 300, 1, 0.0, 0.0);

        assertThat(scanService.mergeFormations(List.of(
                unity, destiny, event(100, 200, 7, 0.0, 0.0), event(100, 300, 7, 0.0, 0.0))))
                .containsExactlyInAnyOrder(unity, destiny);
    }

    @Test
    void repeatedFastPassesAreAllKept() {
        List<RefinedEvent> passes = List.of(event(100, 200, 1, 3.0, 11000.0), event(100, 200, 7, 1.0, 11000.0));

        assertThat(scanService.mergeFormations(passes)).containsExactlyElementsOf(passes);
    }
}
