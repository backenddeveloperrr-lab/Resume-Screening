
package resume_screening.service;

import resume_screening.entity.Resume;
import resume_screening.entity.ResumeBatch;

/**
 * Maps detailed persistence states to the three statuses used by upload history.
 */
public final class HistoryStatusMapper {

    private HistoryStatusMapper() {
    }

    public static String toResumeStatus(Resume.ProcessingStatus status) {
        if (status == null) {
            return "PROCESSING";
        }

        return switch (status) {
            case PROCESSING -> "PROCESSING";
            case COMPLETED -> "COMPLETED";
            case FAILED -> "FAILED";
        };
    }

    public static String toBatchStatus(ResumeBatch.BatchStatus status) {
        if (status == null) {
            return "PROCESSING";
        }

        return switch (status) {
            case UPLOADED -> "PROCESSING";
            case PROCESSING -> "PROCESSING";
            case COMPLETED -> "COMPLETED";
            case PARTIALLY_COMPLETED -> "COMPLETED";
            case NEEDS_REVIEW -> "COMPLETED";
            case FAILED -> "FAILED";
        };
    }
}
