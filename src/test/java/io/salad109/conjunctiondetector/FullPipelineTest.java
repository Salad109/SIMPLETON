package io.salad109.conjunctiondetector;

import io.salad109.conjunctiondetector.conjunction.ConjunctionInfo;
import io.salad109.conjunctiondetector.conjunction.ScanResult;
import io.salad109.conjunctiondetector.ingestion.SyncResult;
import io.salad109.conjunctiondetector.satellite.SatelliteBriefInfo;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

class FullPipelineTest extends AbstractPipelineTest {

    @Test
    void syncAndScanPinsHistoricCollision() throws IOException {
        when(spaceTrackClient.fetchCatalog()).thenReturn(List.of(iridium33(), cosmos2251()));

        ingestionService.sync();
        assertThat(satelliteService.count()).as("both satellites persisted").isEqualTo(2);

        SyncResult syncLog = ingestionLogService.getRecent(1).getFirst();
        assertThat(syncLog.successful()).isTrue();
        assertThat(syncLog.objectsInserted()).isEqualTo(2);
        assertThat(syncLog.objectsSkipped()).isZero();

        conjunctionService.findConjunctions();
        assertThat(conjunctionService.countActive())
                .as("scan must persist at least the historic event").isGreaterThanOrEqualTo(1);

        OffsetDateTime realTca = OffsetDateTime.of(2009, 2, 10, 16, 55, 59, 0, ZoneOffset.UTC);
        List<ConjunctionInfo> events = conjunctionService.getConjunctionInfosByNoradId(24946);
        assertThat(events).as("pipeline produced the Iridium-Cosmos event").anySatisfy(e -> {
            assertThat(e.object1NoradId()).as("canonical NORAD ordering").isEqualTo(22675);
            assertThat(e.object2NoradId()).isEqualTo(24946);
            assertThat(e.tca()).as("TCA within 30s of historic collision")
                    .isCloseTo(realTca, within(30, ChronoUnit.SECONDS));
            assertThat(e.missDistanceKm()).as("pipeline miss distance").isLessThan(5.0);
            assertThat(e.relativeVelocityMS()).as("relative velocity (expected ~11700 m/s)")
                    .isCloseTo(11700, offset(1000.0));
        });

        List<SatelliteBriefInfo> sats = satelliteService.getBriefInfos("", "", "", false, PageRequest.of(0, 10)).getContent();
        assertThat(sats).hasSize(2).allSatisfy(s ->
                assertThat(s.conjunctions()).as("sat %d conjunction_count", s.noradCatId())
                        .isGreaterThanOrEqualTo(1));

        assertThat(search("")).isPositive();
        assertThat(search(" cosmos ")).as("name of object 1").isEqualTo(search(""));
        assertThat(search("24946")).as("NORAD ID of object 2").isEqualTo(search(""));
        assertThat(search("2494")).as("partial NORAD ID").isZero();

        jdbcTemplate.update("UPDATE satellite SET object_type = 'DEBRIS', object_name = 'STARLINK-1' WHERE norad_cat_id = 24946");
        assertThat(filter("DEBRIS", false)).as("type of either object").isEqualTo(search(""));
        assertThat(filter("ROCKET BODY", false)).as("type of neither").isZero();
        assertThat(filter("", true)).as("one Starlink stays").isEqualTo(search(""));
        jdbcTemplate.update("UPDATE satellite SET object_name = 'STARLINK-2' WHERE norad_cat_id = 22675");
        assertThat(filter("", true)).as("two Starlinks are hidden").isZero();

        ScanResult scanLog = scanLogService.getRecent(1).getFirst();
        assertThat(scanLog.satellitesScanned()).isEqualTo(2);
        assertThat(scanLog.conjunctionsDetected()).as("scan log count matches live countActive")
                .isEqualTo((int) conjunctionService.countActive());
        assertThat(scanLog.durationMs()).isNotNegative();
    }

    @Test
    void failedScanIsLoggedAndKeepsOldResults() throws IOException {
        when(spaceTrackClient.fetchCatalog()).thenReturn(List.of(iridium33(), cosmos2251()));
        ingestionService.sync();
        conjunctionService.findConjunctions();
        List<ConjunctionInfo> before = conjunctionService.getConjunctionInfosByNoradId(24946);

        // The next success row reuses ID 1 and fails, after the new conjunctions are already in
        jdbcTemplate.execute("ALTER SEQUENCE scan_log_id_seq RESTART");
        assertThatThrownBy(() -> conjunctionService.findConjunctions()).hasMessageContaining("scan_log_pkey");

        assertThat(conjunctionService.getConjunctionInfosByNoradId(24946)).isNotEmpty().isEqualTo(before);
        assertThat(jdbcTemplate.queryForObject("SELECT error_message FROM scan_log WHERE NOT successful", String.class))
                .contains("scan_log_pkey");
        assertThat(scanLogService.getRecent(10)).extracting(ScanResult::successful).containsExactlyInAnyOrder(true, false);
        assertThat(scanLogService.getLatestSuccessful()).as("the scan behind the current data").isPresent();
    }

    private long search(String query) {
        return conjunctionService.getConjunctions(query, "", false, false, PageRequest.of(0, 10)).getTotalElements();
    }

    private long filter(String type, boolean hideStarlink) {
        long rows = conjunctionService.getConjunctions("", type, hideStarlink, false, PageRequest.of(0, 10)).getTotalElements();
        assertThat(conjunctionService.getPoints("", type, hideStarlink, false)).as("one dot per row").hasSize((int) rows);
        return rows;
    }
}
