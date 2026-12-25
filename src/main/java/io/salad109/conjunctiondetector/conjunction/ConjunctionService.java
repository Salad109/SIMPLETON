package io.salad109.conjunctiondetector.conjunction;

import io.salad109.conjunctiondetector.DataChangedEvent;
import io.salad109.conjunctiondetector.conjunction.internal.*;
import io.salad109.conjunctiondetector.satellite.SatelliteScanInfo;
import io.salad109.conjunctiondetector.satellite.SatelliteService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.commons.lang3.time.StopWatch;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service
public class ConjunctionService {

    private final SatelliteService satelliteService;
    private final ConjunctionRepository conjunctionRepository;
    private final PropagationService propagationService;
    private final ScanService scanService;
    private final CollisionProbabilityService collisionProbabilityService;
    private final ScanLogService scanLogService;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Value("${conjunction.collision-threshold-km:5.0}")
    private double thresholdKm;

    @Value("${conjunction.lookahead-hours:24}")
    private int lookaheadHours;

    @Value("${conjunction.step-seconds:12}")
    private double stepSeconds;

    @Value("${conjunction.knot-gap-seconds:252}")
    private double knotGapSeconds;

    @Value("${conjunction.subwindow-count:4}")
    private int subwindowCount;

    public ConjunctionService(SatelliteService satelliteService,
                              ConjunctionRepository conjunctionRepository,
                              PropagationService propagationService,
                              ScanService scanService,
                              CollisionProbabilityService collisionProbabilityService,
                              ScanLogService scanLogService,
                              TransactionTemplate transactionTemplate,
                              ApplicationEventPublisher eventPublisher,
                              Clock clock) {
        this.satelliteService = satelliteService;
        this.conjunctionRepository = conjunctionRepository;
        this.propagationService = propagationService;
        this.scanService = scanService;
        this.collisionProbabilityService = collisionProbabilityService;
        this.scanLogService = scanLogService;
        this.transactionTemplate = transactionTemplate;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    static void validate(double thresholdKm, int lookaheadHours,
                         double stepSeconds, double knotGapSeconds, int subwindowCount) {
        if (thresholdKm <= 0) throw new IllegalStateException("conjunction.collision-threshold-km must be positive");
        if (lookaheadHours <= 0) throw new IllegalStateException("conjunction.lookahead-hours must be positive");
        if (stepSeconds <= 0) throw new IllegalStateException("conjunction.step-seconds must be positive");
        if (knotGapSeconds <= 0) throw new IllegalStateException("conjunction.knot-gap-seconds must be positive");
        if (subwindowCount <= 0) throw new IllegalStateException("conjunction.subwindow-count must be positive");

        // A subwindow boundary that falls between two steps leaves a sliver of the window unscanned
        double stepsPerSubwindow = lookaheadHours * 3600.0 / subwindowCount / stepSeconds;
        boolean wholeSteps = Math.abs(stepsPerSubwindow - Math.round(stepsPerSubwindow)) < 1e-6;
        if (stepsPerSubwindow < 1 || !wholeSteps)
            throw new IllegalStateException(
                    "conjunction.subwindow-count must split the look-ahead window into whole steps, got "
                            + stepsPerSubwindow);
    }

    @PostConstruct
    void validateProperties() {
        validate(thresholdKm, lookaheadHours, stepSeconds, knotGapSeconds, subwindowCount);
    }

    @Transactional(readOnly = true)
    public Page<ConjunctionInfo> getConjunctions(String query, String type, boolean hideStarlink,
                                                 boolean includeFormations, Pageable pageable) {
        String name = query.strip().toUpperCase(Locale.ROOT);
        int noradId = NumberUtils.toInt(name, -1);
        return conjunctionRepository.getConjunctionInfos(name, noradId, type, hideStarlink, includeFormations, pageable);
    }

    @Transactional(readOnly = true)
    public VisualizationData getVisualizationData(Long id) {
        return conjunctionRepository.getVisualizationData(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Conjunction with ID " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<ConjunctionInfo> getConjunctionInfosByNoradId(int id) {
        return conjunctionRepository.getConjunctionInfosByNoradId(id);
    }

    @Transactional(readOnly = true)
    public List<ConjunctionPoint> getPoints(String query, String type, boolean hideStarlink,
                                            boolean includeFormations) {
        String name = query.strip().toUpperCase(Locale.ROOT);
        int noradId = NumberUtils.toInt(name, -1);
        return conjunctionRepository.getPoints(name, noradId, type, hideStarlink, includeFormations);
    }

    @Transactional(readOnly = true)
    public long countActive() {
        return conjunctionRepository.countActive();
    }

    // Overlapping scans would both keep their results
    public synchronized void findConjunctions() {
        StopWatch stopWatch = StopWatch.createStarted();
        OffsetDateTime startedAt = OffsetDateTime.now(clock);

        try {
            scan(startedAt, stopWatch);
        } catch (RuntimeException | OutOfMemoryError e) {
            scanLogService.saveFailure(startedAt, stopWatch.getTime(),
                    NestedExceptionUtils.getMostSpecificCause(e).getMessage());
            throw e;
        } finally {
            eventPublisher.publishEvent(new DataChangedEvent());
        }
    }

    private void scan(OffsetDateTime startedAt, StopWatch stopWatch) {
        log.info("Starting conjunction screening...");

        // Load satellites
        List<SatelliteScanInfo> satellites = satelliteService.getAllScanInfo();
        log.debug("Loaded {} satellites", satellites.size());

        // Build propagators
        Map<Integer, TLEPropagator> propagators = propagationService.buildPropagators(satellites);

        // Split the lookahead window into subwindows to cap PositionCache memory
        OffsetDateTime windowEnd = startedAt.plusHours(lookaheadHours);
        long subwindowNanos = Duration.between(startedAt, windowEnd).toNanos() / subwindowCount;

        double toleranceKm = ScanService.coarseToleranceKm(stepSeconds, thresholdKm);
        int interpolationStride = PropagationService.knotStride(stepSeconds, knotGapSeconds);
        List<ScanService.RefinedEvent> allRefined = new ArrayList<>();

        for (int w = 0; w < subwindowCount; w++) {
            OffsetDateTime subStart = startedAt.plusNanos(w * subwindowNanos);
            OffsetDateTime subEnd = (w == subwindowCount - 1) ? windowEnd : startedAt.plusNanos((w + 1) * subwindowNanos);

            // SGP4 at stride points
            PropagationService.KnotCache knots = propagationService.computeKnots(
                    propagators, subStart, subEnd, stepSeconds, interpolationStride);

            // Interpolate to full position cache
            PropagationService.PositionCache cache = propagationService.interpolate(knots);

            // Coarse sweep
            List<ScanService.CoarseDetection> detections = scanService.checkPairs(
                    satellites, cache, toleranceKm, toleranceKm);

            // Sort, cluster, reduce to best-per-event
            List<ScanService.CoarseDetection> events = scanService.groupAndReduce(detections);

            // Refine
            List<ScanService.RefinedEvent> refined = scanService.refine(
                    events, cache, propagators, stepSeconds, thresholdKm);
            allRefined.addAll(refined);

            log.debug("Subwindow {}/{}: {} detections, {} events, {} refined",
                    w + 1, subwindowCount, detections.size(), events.size(), refined.size());
        }

        // Merge formations found again in every subwindow
        List<ScanService.RefinedEvent> merged = scanService.mergeFormations(allRefined);

        // Collision probability
        List<Conjunction> conjunctions = merged.parallelStream()
                .map(collisionProbabilityService::computeProbabilityAndBuild)
                .toList();

        // Persist
        transactionTemplate.executeWithoutResult(status -> {
            conjunctionRepository.deleteAllInBatch(); // TRUNCATE would block every page reading the table until commit
            conjunctionRepository.saveAll(conjunctions);
            satelliteService.updateConjunctionCounts();
            scanLogService.saveSuccess(startedAt, stopWatch.getTime(), satellites.size(), conjunctions.size());
        });

        log.info("Conjunction screening completed in {}ms, found {} conjunctions",
                stopWatch.getTime(), conjunctions.size());
    }
}
