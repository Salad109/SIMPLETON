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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Slf4j
@Service
public class StatsService {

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
                ingestionLogService.getRecent(8),
                scanLogService.getRecent(1460) // A year at four a day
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
    @TransactionalEventListener(value = DataChangedEvent.class, phase = TransactionPhase.AFTER_COMPLETION)
    public void evict() {
        log.debug("Stats cache evicted");
    }

    public record StatsSnapshot(
            long satelliteCount,
            long activeConjunctionCount,
            List<ConjunctionInfo> closest,
            CatalogBreakdown breakdown,
            List<SyncResult> recentSyncs,
            List<ScanResult> chartLogs
    ) {
        public StatsSnapshot {
            closest = List.copyOf(closest);
            recentSyncs = List.copyOf(recentSyncs);
            chartLogs = List.copyOf(chartLogs);
        }

        public List<ScanResult> recentScans() {
            return chartLogs.subList(0, Math.min(8, chartLogs.size()));
        }
    }
}
