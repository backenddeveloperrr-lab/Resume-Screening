package resume_screening.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

import resume_screening.dto.CandidateEvaluationDto;
import resume_screening.dto.CandidateEvaluationDto.DimensionScoreDto;

class CandidateEvaluationScoringTests {

    @Test
    void evaluationWithoutJobDescriptionDoesNotCreateAnOverallScore() {
        CandidateEvaluationDto batchEvaluation = new CandidateEvaluationDto();
        batchEvaluation.setDimensionScores(List.of());

        CandidateEvaluationDto singleEvaluation = new CandidateEvaluationDto();
        singleEvaluation.setDimensionScores(List.of());

        new CandidateEvaluationService().calculateFinalScore(batchEvaluation);
        new CandidateScoreCalculationService().calculateFinalScore(singleEvaluation);

        assertNull(batchEvaluation.getOverallScore());
        assertEquals(0.0, batchEvaluation.getEvidenceCoverage());
        assertEquals("LOW", batchEvaluation.getEvaluationConfidence());
        assertNull(singleEvaluation.getOverallScore());
        assertEquals(0.0, singleEvaluation.getEvidenceCoverage());
        assertEquals("LOW", singleEvaluation.getEvaluationConfidence());
    }

    @Test
    void jobDescriptionEvaluationUsesTheSingleRoleMatchScore() {
        CandidateEvaluationDto batchEvaluation = jobMatchEvaluation(76.35);
        CandidateEvaluationDto singleEvaluation = jobMatchEvaluation(76.35);

        new CandidateEvaluationService().calculateFinalScore(batchEvaluation);
        new CandidateScoreCalculationService().calculateFinalScore(singleEvaluation);

        assertEquals(76.35, batchEvaluation.getOverallScore());
        assertEquals(76.35, singleEvaluation.getOverallScore());
        assertEquals("MEDIUM", batchEvaluation.getEvaluationConfidence());
        assertEquals("MEDIUM", singleEvaluation.getEvaluationConfidence());
        assertEquals(100.0, batchEvaluation.getEvidenceCoverage());
        assertEquals(100.0, singleEvaluation.getEvidenceCoverage());
    }

    private CandidateEvaluationDto jobMatchEvaluation(double score) {
        DimensionScoreDto dimension = new DimensionScoreDto();
        dimension.setDimension("JOB_MATCH");
        dimension.setWeight(100);
        dimension.setScore(score);
        dimension.setStatus("ASSESSED");

        CandidateEvaluationDto evaluation = new CandidateEvaluationDto();
        evaluation.setDimensionScores(List.of(dimension));
        return evaluation;
    }
}
