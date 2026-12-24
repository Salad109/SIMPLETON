package io.salad109.conjunctiondetector.ingestion;

import io.salad109.conjunctiondetector.ingestion.internal.IngestionLog;
import io.salad109.conjunctiondetector.ingestion.internal.IngestionLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class IngestionLogService {

    private final IngestionLogRepository ingestionLogRepository;
    private final Clock clock;

    public IngestionLogService(IngestionLogRepository ingestionLogRepository, Clock clock) {
        this.ingestionLogRepository = ingestionLogRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<SyncResult> getRecent(int n) {
        return ingestionLogRepository.findRecent(PageRequest.of(0, n));
    }

    @Transactional
    void saveSuccess(OffsetDateTime startedAt, int objectsInserted, int objectsUpdated, int objectsUnchanged,
                     int objectsSkipped, int objectsDeleted) {
        ingestionLogRepository.save(new IngestionLog(
                null,
                startedAt,
                OffsetDateTime.now(clock),
                objectsInserted,
                objectsUpdated,
                objectsUnchanged,
                objectsSkipped,
                objectsDeleted,
                true,
                null
        ));
    }

    @Transactional
    void saveFailure(OffsetDateTime startedAt, String errorMessage) {
        ingestionLogRepository.save(new IngestionLog(
                null,
                startedAt,
                OffsetDateTime.now(clock),
                0,
                0,
                0,
                0,
                0,
                false,
                errorMessage
        ));
    }
}
