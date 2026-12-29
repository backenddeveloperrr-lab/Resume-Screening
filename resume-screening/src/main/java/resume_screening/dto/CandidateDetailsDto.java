package resume_screening.dto;

import java.util.List;

import lombok.Data;

@Data
public class CandidateDetailsDto {

    private Long id;
    private String name;
    private String email;
    private String phone;
    private String location;
    private String category;

    private Double overallScore;

    private Double mastersPercentage;

    private List<String> skills;

    private List<EducationDto> education;

    private List<ExperienceDto> experience;

    private List<ProjectDto> projects;

    // Complete AI Evaluation Report
    private CandidateEvaluationDto aiEvaluation;
}