package resume_screening.service;

public record ProcessingFailure(
        String code,
        String failureReason,
        String suggestedAction,
        String failureDetails) {
}

