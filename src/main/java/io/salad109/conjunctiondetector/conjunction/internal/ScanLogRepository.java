package io.salad109.conjunctiondetector.conjunction.internal;

import io.salad109.conjunctiondetector.conjunction.ScanResult;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ScanLogRepository extends JpaRepository<ScanLog, Integer> {

    @Query("""
            SELECT s.startedAt, s.durationMs, s.satellitesScanned, s.conjunctionsDetected, s.successful
            FROM ScanLog s
            ORDER BY s.startedAt DESC, s.id DESC
            """)
    List<ScanResult> findRecent(Pageable pageable);

    Optional<ScanResult> findFirstBySuccessfulTrueOrderByStartedAtDescIdDesc();
}
