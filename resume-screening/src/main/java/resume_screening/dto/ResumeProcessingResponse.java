
package resume_screening.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import lombok.Data;

@Data
public class ResumeProcessingResponse {

    private boolean success;

    private Long candidateId;

    private String name;
    private String email;
    private String phone;
    private String location;

    private List<EducationDto> education;
    private List<ExperienceDto> experience;
    private List<ProjectDto> projects;
    private List<String> skills;
    private List<String> certifications;
    private List<String> achievements;

    private String primaryCategory;

    private BigDecimal matchScore;

    private String classificationStatus;

    // New AI evaluation information
    private Double overallScore;

    private String evaluationConfidence;

    private Double evidenceCoverage;

    private String primaryDomain;

    private CandidateEvaluationDto evaluation;

    private Map<String, Object> jobMatch;
}
