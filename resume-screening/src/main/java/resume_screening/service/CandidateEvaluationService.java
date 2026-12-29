
package resume_screening.service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import resume_screening.dto.CandidateEvaluationDto;

@Service
public class CandidateEvaluationService {

    private static final Map<String, Integer> WEIGHTS = Map.of(
            "TECHNICAL_SKILLS", 20,
            "TECHNOLOGIES_FRAMEWORKS", 15,
            "PROJECT_QUALITY", 20,
            "DOMAIN_SPECIALIZATION", 15,
            "PROBLEM_SOLVING", 10,
            "CERTIFICATIONS_LEARNING", 10,
            "ACADEMIC_PERFORMANCE", 10
    );

    public CandidateEvaluationDto calculateFinalScore(CandidateEvaluationDto evaluation) {

        if (evaluation == null
                || evaluation.getDimensionScores() == null
                || evaluation.getDimensionScores().size() != WEIGHTS.size()) {

            throw new IllegalArgumentException(
                    "Invalid candidate evaluation data.");
        }

        BigDecimal weightedTotal = BigDecimal.ZERO;

        int assessedWeight = 0;

        Set<String> receivedDimensions = new HashSet<>();

        for (CandidateEvaluationDto.DimensionScoreDto dimension :
            evaluation.getDimensionScores()) {
            if (dimension == null
                    || dimension.getDimension() == null) {

                throw new IllegalArgumentException(
                        "Invalid evaluation dimension.");
            }

            String dimensionName = dimension.getDimension();

            if (!WEIGHTS.containsKey(dimensionName)
                    || !receivedDimensions.add(dimensionName)) {

                throw new IllegalArgumentException(
                        "Invalid or duplicate dimension: "
                                + dimensionName);
            }

            int fixedWeight = WEIGHTS.get(dimensionName);

            if (dimension.getWeight() == null
                    || !dimension.getWeight().equals(fixedWeight)) {

                throw new IllegalArgumentException(
                        "Incorrect weight for " + dimensionName);
            }

            String status = dimension.getStatus();

            if ("ASSESSED".equals(status)) {

            	Double score = dimension.getScore();
                if (score == null || score < 0 || score > 100) {

                    throw new IllegalArgumentException(
                            "Invalid score for " + dimensionName);
                }

                BigDecimal contribution =
                        BigDecimal.valueOf(score)
                                .multiply(BigDecimal.valueOf(fixedWeight));

                weightedTotal = weightedTotal.add(contribution);

                assessedWeight += fixedWeight;

            } else if ("NOT_MENTIONED".equals(status)
                    || "INSUFFICIENT_EVIDENCE".equals(status)) {

                if (dimension.getScore() != null) {

                    throw new IllegalArgumentException(
                            "Unevaluated dimension must have null score.");
                }

            } else {

                throw new IllegalArgumentException(
                        "Invalid status for " + dimensionName);
            }
        }

        if (!receivedDimensions.equals(WEIGHTS.keySet())) {

            throw new IllegalArgumentException(
                    "All seven evaluation dimensions are required.");
        }

        // Calculate evidence coverage

        evaluation.setEvidenceCoverage((double) assessedWeight);

        // Calculate evaluation confidence

        String confidence;

        if (assessedWeight >= 80) {
            confidence = "HIGH";
        } else if (assessedWeight >= 50) {
            confidence = "MEDIUM";
        } else {
            confidence = "LOW";
        }

        evaluation.setEvaluationConfidence(confidence);

        // Normalize by assessed weight so missing evidence is not treated as zero performance.

        if (assessedWeight == 0) {

            evaluation.setOverallScore(null);

        } else {

            BigDecimal finalScore =
                    weightedTotal.divide(
                            BigDecimal.valueOf(assessedWeight),
                            2,
                            RoundingMode.HALF_UP);

            evaluation.setOverallScore(finalScore.doubleValue());
        }

        return evaluation;
    }
}
