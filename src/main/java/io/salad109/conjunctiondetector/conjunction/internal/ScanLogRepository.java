package io.salad109.conjunctiondetector.conjunction.internal;

import io.salad109.conjunctiondetector.conjunction.ScanResult;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ScanLogRepository extends JpaRepository<ScanLog, Integer> {

    @Query("""
            SELECT s.startedAt, s.durationMs, s.satellitesScanned, s.conjunctionsDetected
            FROM ScanLog s
            WHERE s.successful = true
            ORDER BY s.startedAt DESC
            """)
    List<ScanResult> findRecent(Pageable pageable);
}
