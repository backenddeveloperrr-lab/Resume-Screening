
package resume_screening.service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import resume_screening.dto.CandidateEvaluationDto;
import resume_screening.dto.CandidateEvaluationDto.DimensionScoreDto;

@Service
public class CandidateScoreCalculationService {

    private static final Map<String, Integer> FIXED_WEIGHTS = Map.of(
            "TECHNICAL_SKILLS", 20,
            "TECHNOLOGIES_FRAMEWORKS", 15,
            "PROJECT_QUALITY", 20,
            "DOMAIN_SPECIALIZATION", 15,
            "PROBLEM_SOLVING", 10,
            "CERTIFICATIONS_LEARNING", 10,
            "ACADEMIC_PERFORMANCE", 10
    );

    public CandidateEvaluationDto calculateFinalScore(
            CandidateEvaluationDto evaluation) {

        if (evaluation == null
                || evaluation.getDimensionScores() == null) {
            throw new IllegalArgumentException(
                    "Evaluation data is missing.");
        }

        if (evaluation.getDimensionScores().size()
                != FIXED_WEIGHTS.size()) {
            throw new IllegalArgumentException(
                    "Exactly seven evaluation dimensions are required.");
        }

        Map<String, DimensionScoreDto> dimensions = new HashMap<>();

        for (DimensionScoreDto dimension
                : evaluation.getDimensionScores()) {

            if (dimension.getDimension() == null
                    || dimensions.put(
                            dimension.getDimension(), dimension) != null) {
                throw new IllegalArgumentException(
                        "Duplicate or missing evaluation dimension.");
            }
        }

        double weightedTotal = 0;
        int assessedWeight = 0;

        for (Map.Entry<String, Integer> entry
                : FIXED_WEIGHTS.entrySet()) {

            String dimensionName = entry.getKey();
            int fixedWeight = entry.getValue();

            DimensionScoreDto dimension =
                    dimensions.get(dimensionName);

            if (dimension == null) {
                throw new IllegalArgumentException(
                        "Missing evaluation dimension: "
                                + dimensionName);
            }

            // Never trust weights returned by AI.
            dimension.setWeight(fixedWeight);

            String status = dimension.getStatus();

            if (status == null) {
                throw new IllegalArgumentException(
                        "Missing status for " + dimensionName);
            }

            if ("ASSESSED".equals(status)) {

                Double score = dimension.getScore();

                if (score == null || score < 0 || score > 100) {
                    throw new IllegalArgumentException(
                            "Invalid score for " + dimensionName);
                }

                weightedTotal += score * fixedWeight;
                assessedWeight += fixedWeight;

            } else if ("NOT_MENTIONED".equals(status)
                    || "INSUFFICIENT_EVIDENCE".equals(status)) {

                if (dimension.getScore() != null) {
                    throw new IllegalArgumentException(
                            "Unevaluated dimensions must have null scores.");
                }

            } else {
                throw new IllegalArgumentException(
                        "Invalid status for " + dimensionName);
            }
        }

        // Calculate evidence coverage.
        double evidenceCoverage = assessedWeight;

        evaluation.setEvidenceCoverage(evidenceCoverage);

        // Calculate confidence based on available evidence.
        if (evidenceCoverage >= 80) {
            evaluation.setEvaluationConfidence("HIGH");

        } else if (evidenceCoverage >= 50) {
            evaluation.setEvaluationConfidence("MEDIUM");

        } else {
            evaluation.setEvaluationConfidence("LOW");
        }

        // Missing dimensions contribute no points; coverage reports how much was assessed.
        if (assessedWeight > 0) {

            // Average only dimensions supported by evidence. Missing education or certifications
            // reduce evidence coverage, but do not automatically count as zero marks.
            double finalScore =
                    weightedTotal / assessedWeight;

            evaluation.setOverallScore(
                    Math.round(finalScore * 100.0) / 100.0
            );

        } else {
            evaluation.setOverallScore(null);
        }

        return evaluation;
    }
}
