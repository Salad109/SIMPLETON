package io.salad109.conjunctiondetector.ui.internal;

import io.salad109.conjunctiondetector.conjunction.ConjunctionPoint;
import io.salad109.conjunctiondetector.conjunction.ConjunctionService;
import io.salad109.conjunctiondetector.conjunction.ScanLogService;
import io.salad109.conjunctiondetector.ingestion.IngestionLogService;
import io.salad109.conjunctiondetector.satellite.OrbitPoint;
import io.salad109.conjunctiondetector.satellite.SatelliteDetails;
import io.salad109.conjunctiondetector.satellite.SatelliteService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
public class UiController {

    private final ConjunctionService conjunctionService;
    private final IngestionLogService ingestionLogService;
    private final ScanLogService scanLogService;
    private final SatelliteService satelliteService;
    private final StatsService statsService;
    private final int thresholdKm;
    private final int lookaheadHours;

    public UiController(ConjunctionService conjunctionService, IngestionLogService ingestionLogService,
                        ScanLogService scanLogService, SatelliteService satelliteService,
                        StatsService statsService,
                        @Value("${conjunction.collision-threshold-km}") double thresholdKm,
                        @Value("${conjunction.lookahead-hours}") int lookaheadHours) {
        this.conjunctionService = conjunctionService;
        this.ingestionLogService = ingestionLogService;
        this.scanLogService = scanLogService;
        this.satelliteService = satelliteService;
        this.statsService = statsService;
        this.thresholdKm = (int) thresholdKm;
        this.lookaheadHours = lookaheadHours;
    }

    // Rows with equal values would be shuffled between pages without a tiebreaker
    private static Pageable withTiebreaker(Pageable page, String id) {
        return PageRequest.of(page.getPageNumber(), page.getPageSize(), page.getSort().and(Sort.by(id)));
    }

    private void addScanSettings(Model model) {
        model.addAttribute("thresholdKm", thresholdKm);
        model.addAttribute("lookaheadHours", lookaheadHours);
    }

    @GetMapping("/")
    public String stats(Model model) {
        model.addAttribute("snap", statsService.getSnapshot());
        addScanSettings(model);
        return "stats";
    }

    @GetMapping("/conjunctions")
    public String conjunctions(@SortDefault(sort = "tca", direction = Sort.Direction.ASC) Pageable pageable,
                               @RequestParam(defaultValue = "") String q,
                               @RequestParam(defaultValue = "") String type,
                               @RequestParam(defaultValue = "false") boolean hideStarlink,
                               @RequestParam(defaultValue = "false") boolean includeFormations,
                               Model model) {
        model.addAttribute("page", conjunctionService.getConjunctions(
                q, type, hideStarlink, includeFormations, withTiebreaker(pageable, "id")));
        model.addAttribute("q", q);
        model.addAttribute("type", type);
        model.addAttribute("hideStarlink", hideStarlink);
        model.addAttribute("includeFormations", includeFormations);
        model.addAttribute("scan", scanLogService.getLatestSuccessful().orElse(null));
        addScanSettings(model);
        return "conjunctions";
    }

    @GetMapping("/conjunctions/{id}")
    public String conjunction(@PathVariable Long id, Model model) {
        model.addAttribute("c", conjunctionService.getVisualizationData(id));
        return "conjunction";
    }

    @GetMapping("/catalog")
    public String catalog(@SortDefault(sort = "noradCatId", direction = Sort.Direction.ASC) Pageable pageable,
                          @RequestParam(defaultValue = "") String q,
                          @RequestParam(defaultValue = "") String type,
                          @RequestParam(defaultValue = "") String orbit,
                          @RequestParam(defaultValue = "false") boolean withConjunctions,
                          Model model) {
        model.addAttribute("page", satelliteService.getBriefInfos(
                q, type, orbit, withConjunctions, withTiebreaker(pageable, "noradCatId")));
        model.addAttribute("total", satelliteService.count());
        model.addAttribute("q", q);
        model.addAttribute("type", type);
        model.addAttribute("orbit", orbit);
        model.addAttribute("withConjunctions", withConjunctions);
        model.addAttribute("sync", ingestionLogService.getRecent(1).stream().findFirst().orElse(null));
        return "catalog";
    }

    @GetMapping("/satellites/{noradId}")
    public String satellite(@PathVariable int noradId, Model model) {
        SatelliteDetails satellite = satelliteService.getDetailsByCatalogId(noradId);
        model.addAttribute("satellite", satellite);
        model.addAttribute("sameLaunch", satelliteService.getSameLaunch(satellite.objectId()));
        model.addAttribute("conjunctions", conjunctionService.getConjunctionInfosByNoradId(noradId));
        return "satellite";
    }

    @GetMapping("/playground")
    public String playground() {
        return "playground";
    }

    @GetMapping("/points/conjunctions")
    @ResponseBody
    public List<ConjunctionPoint> conjunctionPoints(@RequestParam(defaultValue = "") String q,
                                                    @RequestParam(defaultValue = "") String type,
                                                    @RequestParam(defaultValue = "false") boolean hideStarlink,
                                                    @RequestParam(defaultValue = "false") boolean includeFormations) {
        return statsService.getConjunctionPoints(q, type, hideStarlink, includeFormations);
    }

    @GetMapping("/points/orbits")
    @ResponseBody
    public List<OrbitPoint> orbitPoints(@RequestParam(defaultValue = "") String q,
                                        @RequestParam(defaultValue = "") String type,
                                        @RequestParam(defaultValue = "") String orbit,
                                        @RequestParam(defaultValue = "false") boolean withConjunctions) {
        return statsService.getOrbitPoints(q, type, orbit, withConjunctions);
    }
}
