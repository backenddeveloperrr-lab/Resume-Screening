package resume_screening.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import resume_screening.entity.Resume;
import resume_screening.entity.ResumeBatch;
import resume_screening.entity.ScreeningResult;

class HistoryStatusMapperTests {

    @Test
    void resumeLifecycleUsesOnlyThreeStatuses() {
        assertEquals(java.util.Set.of("PROCESSING", "COMPLETED", "FAILED"),
                java.util.Arrays.stream(Resume.ProcessingStatus.values())
                        .map(Enum::name).collect(java.util.stream.Collectors.toSet()));
        assertEquals("PROCESSING", HistoryStatusMapper.toResumeStatus(Resume.ProcessingStatus.PROCESSING));
        assertEquals("COMPLETED", HistoryStatusMapper.toResumeStatus(Resume.ProcessingStatus.COMPLETED));
        assertEquals("FAILED", HistoryStatusMapper.toResumeStatus(Resume.ProcessingStatus.FAILED));
    }

    @Test
    void batchLifecycleUsesOnlyThreeStatuses() {
        assertEquals(java.util.Set.of("PROCESSING", "COMPLETED", "FAILED"),
                java.util.Arrays.stream(ResumeBatch.BatchStatus.values())
                        .map(Enum::name).collect(java.util.stream.Collectors.toSet()));
        assertEquals("PROCESSING", HistoryStatusMapper.toBatchStatus(ResumeBatch.BatchStatus.PROCESSING));
        assertEquals("COMPLETED", HistoryStatusMapper.toBatchStatus(ResumeBatch.BatchStatus.COMPLETED));
        assertEquals("FAILED", HistoryStatusMapper.toBatchStatus(ResumeBatch.BatchStatus.FAILED));
    }

    @Test
    void screeningClassificationHasNoReviewStatus() {
        assertEquals(java.util.Set.of("COMPLETED", "FAILED"),
                java.util.Arrays.stream(ScreeningResult.ClassificationStatus.values())
                        .map(Enum::name).collect(java.util.stream.Collectors.toSet()));
    }
}

