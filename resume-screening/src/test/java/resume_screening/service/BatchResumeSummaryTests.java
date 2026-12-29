package resume_screening.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import resume_screening.entity.ResumeBatch;

class BatchResumeSummaryTests {

    @Test
    void allSuccessfulResumesProduceCompletedBatch() {
        assertEquals(ResumeBatch.BatchStatus.COMPLETED,
                BatchResumeProcessingService.summarizeBatch(50, 50, 0, 50));
    }

    @Test
    void anyTechnicalFailureProducesFailedBatchAndCountsRemainConsistent() {
        assertEquals(ResumeBatch.BatchStatus.FAILED,
                BatchResumeProcessingService.summarizeBatch(50, 47, 3, 50));
    }

    @Test
    void rejectsSummaryThatDoesNotAccountForEveryResume() {
        assertThrows(IllegalStateException.class,
                () -> BatchResumeProcessingService.summarizeBatch(22, 1, 20, 21));
    }
}

