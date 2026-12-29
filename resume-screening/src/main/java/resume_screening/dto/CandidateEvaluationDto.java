
package resume_screening.dto;

import java.util.List;
import lombok.Data;

@Data
public class CandidateEvaluationDto {

    // Overall evaluation
    private Double overallScore;
    private String evaluationConfidence;
    private Double evidenceCoverage;

    // Candidate domain identification
    private String primaryDomain;
    private String secondaryDomain;
    private List<String> otherDomains;

    // Seven evaluation dimensions
    private List<DimensionScoreDto> dimensionScores;

    // Technical skills evaluation
    private List<TechnicalSkillDto> technicalSkills;

    // Detailed project evaluation
    private List<ProjectEvaluationDto> projectsEvaluation;

    // Domain analysis
    private DomainAnalysisDto domainAnalysis;

    // Additional candidate information
    private List<String> certifications;
    private List<String> achievements;

    // AI insights
    private List<String> strengths;
    private List<String> improvementAreas;
    private List<String> missingInformation;

    private String finalAssessment;

    @Data
    public static class DimensionScoreDto {

        private String dimension;
        private Integer weight;
        private Double score;
        private String status;
        private String reason;
        private List<String> evidence;
    }

    @Data
    public static class TechnicalSkillDto {

        private String name;
        private String level;
        private String evidence;
    }

    @Data
    public static class ProjectEvaluationDto {

        private String projectName;
        private String complexity;
        private String problemSolved;
        private List<String> technologies;
        private String individualContribution;
        private String practicalValue;
        private String evaluationReason;
    }

    @Data
    public static class DomainAnalysisDto {

        private String primaryDomain;
        private String secondaryDomain;
        private List<String> otherDomains;
        private List<String> supportingEvidence;
    }
}
