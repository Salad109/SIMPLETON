package io.salad109.conjunctiondetector.ui.internal;

import io.salad109.conjunctiondetector.DataChangedEvent;
import io.salad109.conjunctiondetector.conjunction.ConjunctionInfo;
import io.salad109.conjunctiondetector.conjunction.ConjunctionPoint;
import io.salad109.conjunctiondetector.conjunction.ConjunctionService;
import io.salad109.conjunctiondetector.conjunction.ScanLogService;
import io.salad109.conjunctiondetector.conjunction.ScanResult;
import io.salad109.conjunctiondetector.ingestion.IngestionLogService;
import io.salad109.conjunctiondetector.ingestion.SyncResult;
import io.salad109.conjunctiondetector.satellite.OrbitPoint;
import io.salad109.conjunctiondetector.satellite.SatelliteService;
import io.salad109.conjunctiondetector.satellite.SatelliteService.CatalogBreakdown;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class StatsService {

    private static final int YEAR = 1460; // At four runs a day

    private final SatelliteService satelliteService;
    private final ConjunctionService conjunctionService;
    private final ScanLogService scanLogService;
    private final IngestionLogService ingestionLogService;

    public StatsService(SatelliteService satelliteService,
                        ConjunctionService conjunctionService,
                        ScanLogService scanLogService,
                        IngestionLogService ingestionLogService) {
        this.satelliteService = satelliteService;
        this.conjunctionService = conjunctionService;
        this.scanLogService = scanLogService;
        this.ingestionLogService = ingestionLogService;
    }

    @Cacheable("stats")
    public StatsSnapshot getSnapshot() {
        log.debug("Computing fresh stats snapshot");
        return new StatsSnapshot(
                satelliteService.count(),
                conjunctionService.countActive(),
                conjunctionService.getConjunctions(
                        "", "", false, false, PageRequest.of(0, 8, Sort.by("missDistanceKm"))).getContent(),
                satelliteService.getCatalogBreakdown(8),
                ingestionLogService.getRecent(YEAR),
                scanLogService.getRecent(YEAR)
        );
    }

    // Only the unfiltered dots are cached, or every search anyone types would stay in memory
    @Cacheable(cacheNames = "stats", key = "'conjunction-points'",
            condition = "#q.isEmpty() and #type.isEmpty() and !#hideStarlink and !#includeFormations")
    public List<ConjunctionPoint> getConjunctionPoints(String q, String type, boolean hideStarlink,
                                                       boolean includeFormations) {
        return conjunctionService.getPoints(q, type, hideStarlink, includeFormations);
    }

    @Cacheable(cacheNames = "stats", key = "'orbit-points'",
            condition = "#q.isEmpty() and #type.isEmpty() and #orbit.isEmpty() and !#withConjunctions")
    public List<OrbitPoint> getOrbitPoints(String q, String type, String orbit, boolean withConjunctions) {
        return satelliteService.getOrbitPoints(q, type, orbit, withConjunctions);
    }

    @CacheEvict(value = "stats", allEntries = true)
    @EventListener(DataChangedEvent.class)
    public void evict() {
        log.debug("Stats cache evicted");
    }

    public record StatsSnapshot(
            long satelliteCount,
            long activeConjunctionCount,
            List<ConjunctionInfo> closest,
            CatalogBreakdown breakdown,
            List<SyncResult> syncs,
            List<ScanResult> scans
    ) {
        public StatsSnapshot {
            closest = List.copyOf(closest);
            syncs = List.copyOf(syncs);
            scans = List.copyOf(scans);
        }

        public List<ScanResult> recentScans() {
            return scans.subList(0, Math.min(8, scans.size()));
        }

        public List<SyncResult> recentSyncs() {
            return syncs.subList(0, Math.min(8, syncs.size()));
        }

        public List<ScanResult> successfulScans() {
            return scans.stream().filter(ScanResult::successful).toList();
        }

        public List<SyncResult> successfulSyncs() {
            return syncs.stream().filter(SyncResult::successful).toList();
        }
    }
}
