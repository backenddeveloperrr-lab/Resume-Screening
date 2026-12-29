
package resume_screening.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import tools.jackson.databind.json.JsonMapper;

import resume_screening.dto.CandidateDetailsDto;
import resume_screening.dto.CandidateEvaluationDto;
import resume_screening.dto.CandidateListDto;
import resume_screening.dto.EducationDto;
import resume_screening.dto.ExperienceDto;
import resume_screening.dto.ProjectDto;
import resume_screening.dto.TopCandidateDto;

import resume_screening.entity.Candidate;
import resume_screening.entity.CandidateEvaluation;
import resume_screening.entity.ScreeningResult;

import resume_screening.repository.CandidateRepository;
import resume_screening.repository.CandidateSkillRepository;
import resume_screening.repository.CandidateEvaluationRepository;
import resume_screening.repository.EducationRepository;
import resume_screening.repository.ExperienceRepository;
import resume_screening.repository.ProjectRepository;
import resume_screening.repository.ResumeRepository;
import resume_screening.repository.ScreeningResultRepository;

@Service
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final CandidateSkillRepository candidateSkillRepository;
    private final EducationRepository educationRepository;
    private final ExperienceRepository experienceRepository;
    private final ProjectRepository projectRepository;
    private final ScreeningResultRepository screeningResultRepository;
    private final CandidateEvaluationRepository candidateEvaluationRepository;
    private final ResumeRepository resumeRepository;
    private final JsonMapper objectMapper;

    public CandidateService(
            CandidateRepository candidateRepository,
            CandidateSkillRepository candidateSkillRepository,
            EducationRepository educationRepository,
            ExperienceRepository experienceRepository,
            ProjectRepository projectRepository,
            ScreeningResultRepository screeningResultRepository,
            CandidateEvaluationRepository candidateEvaluationRepository,
            ResumeRepository resumeRepository,
            JsonMapper objectMapper) {

        this.candidateRepository = candidateRepository;
        this.candidateSkillRepository = candidateSkillRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.projectRepository = projectRepository;
        this.screeningResultRepository = screeningResultRepository;
        this.candidateEvaluationRepository = candidateEvaluationRepository;
        this.resumeRepository = resumeRepository;
        this.objectMapper = objectMapper;
    }

    public List<Candidate> getAllCandidates() {
        return candidateRepository.findAll();
    }

    public List<CandidateListDto> getAllCandidatesForList() {

        return candidateRepository.findAll().stream()
                .map(candidate -> {

                    CandidateListDto dto = new CandidateListDto();

                    dto.setId(candidate.getId());
                    dto.setName(candidate.getName());
                    dto.setEmail(candidate.getEmail());
                    dto.setLocation(candidate.getLocation());

                    if (candidate.getCategory() != null) {
                        dto.setCategory(candidate.getCategory().getCategoryName());
                    }

                    dto.setSkills(
                            candidateSkillRepository
                                    .findByCandidate_Id(candidate.getId())
                                    .stream()
                                    .map(cs -> cs.getSkill().getSkillName())
                                    .collect(Collectors.toList())
                    );

                    Optional<ScreeningResult> result =
                            screeningResultRepository
                                    .findTopByCandidate_IdOrderByClassifiedAtDesc(
                                            candidate.getId()
                                    );

                    if (result.isPresent()) {

                        ScreeningResult screeningResult = result.get();

                        dto.setMatchScore(
                                screeningResult.getMatchScore()
                        );

                        if (screeningResult.getClassificationStatus() != null) {
                            dto.setClassificationStatus(
                                    screeningResult.getClassificationStatus().name()
                            );
                        }
                    }

                    resumeRepository.findFirstByCandidate_IdOrderByUploadedAtDesc(candidate.getId())
                            .flatMap(resume -> candidateEvaluationRepository.findByResume_Id(resume.getId()))
                            .map(CandidateEvaluation::getOverallScore)
                            .ifPresent(dto::setOverallScore);

                    return dto;

                })
                .collect(Collectors.toList());
    }

    public List<CandidateListDto> getCandidatesByMatchScoreRange(
            BigDecimal min, BigDecimal max) {

        return getAllCandidatesForList().stream()
                .filter(candidate ->
                        candidate.getMatchScore() != null
                        && candidate.getMatchScore().compareTo(min) >= 0
                        && candidate.getMatchScore().compareTo(max) <= 0
                )
                .collect(Collectors.toList());
    }

    public List<TopCandidateDto> getOverallTopCandidates(int limit) {

        return getAllCandidatesForList().stream()
                .filter(candidate ->
                        candidate.getOverallScore() != null
                        && "COMPLETED".equals(candidate.getClassificationStatus())
                )
                .sorted((a, b) ->
                        b.getOverallScore().compareTo(a.getOverallScore())
                )
                .limit(limit)
                .map(candidate -> {

                    TopCandidateDto dto = new TopCandidateDto();

                    dto.setId(candidate.getId());
                    dto.setName(candidate.getName());
                    dto.setEmail(candidate.getEmail());
                    dto.setCategory(candidate.getCategory());
                    dto.setMatchScore(candidate.getMatchScore());
                    dto.setOverallScore(candidate.getOverallScore());
                    dto.setSkills(candidate.getSkills());

                    return dto;
                })
                .collect(Collectors.toList());
    }

    public Optional<Candidate> getCandidateById(Long id) {
        return candidateRepository.findById(id);
    }

    public Optional<Candidate> getCandidateByEmail(String email) {
        return candidateRepository.findByEmail(email);
    }

    public Candidate saveCandidate(Candidate candidate) {
        return candidateRepository.save(candidate);
    }

    public Optional<CandidateDetailsDto> getCandidateDetails(Long id) {

        Optional<Candidate> optionalCandidate =
                candidateRepository.findById(id);

        if (optionalCandidate.isEmpty()) {
            return Optional.empty();
        }

        Candidate candidate = optionalCandidate.get();

        CandidateDetailsDto dto = new CandidateDetailsDto();

        dto.setId(candidate.getId());
        dto.setName(candidate.getName());
        dto.setEmail(candidate.getEmail());
        dto.setPhone(candidate.getPhone());
        dto.setLocation(candidate.getLocation());

        if (candidate.getCategory() != null) {
            dto.setCategory(candidate.getCategory().getCategoryName());
        }

        dto.setSkills(
                candidateSkillRepository.findByCandidate_Id(id).stream()
                        .map(cs -> cs.getSkill().getSkillName())
                        .collect(Collectors.toList())
        );

        // Education details
        dto.setEducation(
                educationRepository.findAll().stream()
                        .filter(e -> e.getCandidate().getId().equals(id))
                        .map(e -> {

                            EducationDto ed = new EducationDto();

                            ed.setDegree(e.getDegree());
                            ed.setBranch(e.getBranch());
                            ed.setCollege(e.getCollege());
                            ed.setGraduationYear(e.getGraduationYear());
                            ed.setPercentageOrCgpa(e.getPercentageOrCgpa());
                            ed.setMarksType(e.getMarksType());
                            ed.setEducationLevel(e.getEducationLevel());

                            return ed;
                        })
                        .collect(Collectors.toList())
        );

        dto.setMastersPercentage(
                dto.getEducation().stream()
                        .filter(e -> "MASTERS".equalsIgnoreCase(e.getEducationLevel()))
                        .filter(e -> "PERCENTAGE".equalsIgnoreCase(e.getMarksType()))
                        .sorted((left, right) -> {
                            Integer leftYear = left.getGraduationYear();
                            Integer rightYear = right.getGraduationYear();
                            if (leftYear == null && rightYear == null) return 0;
                            if (leftYear == null) return 1;
                            if (rightYear == null) return -1;
                            return rightYear.compareTo(leftYear);
                        })
                        .map(EducationDto::getPercentageOrCgpa)
                        .filter(java.util.Objects::nonNull)
                        .findFirst()
                        .orElse(null)
        );

        // Experience details
        dto.setExperience(
                experienceRepository.findAll().stream()
                        .filter(e -> e.getCandidate().getId().equals(id))
                        .map(e -> {

                            ExperienceDto ex = new ExperienceDto();

                            ex.setCompanyName(e.getCompanyName());
                            ex.setJobTitle(e.getJobTitle());
                            ex.setDuration(e.getDuration());
                            ex.setDescription(e.getDescription());
                            ex.setExperienceType(e.getExperienceType());

                            return ex;
                        })
                        .collect(Collectors.toList())
        );

        // Project details
        dto.setProjects(
                projectRepository.findAll().stream()
                        .filter(p -> p.getCandidate().getId().equals(id))
                        .map(p -> {

                            ProjectDto project = new ProjectDto();

                            project.setProjectName(p.getProjectName());
                            project.setDescription(p.getDescription());
                            project.setRole(p.getRole());

                            if (p.getTechnologies() != null) {
                                project.setTechnologies(
                                        List.of(p.getTechnologies().split(",\\s*"))
                                );
                            }

                            return project;
                        })
                        .collect(Collectors.toList())
        );

        // AI Evaluation Report
        Optional<resume_screening.entity.Resume> latestResume =
                resumeRepository.findFirstByCandidate_IdOrderByUploadedAtDesc(id);

        if (latestResume.isPresent()) {

            Optional<CandidateEvaluation> savedEvaluation =
                    candidateEvaluationRepository.findByResume_Id(
                            latestResume.get().getId()
                    );

            if (savedEvaluation.isPresent()) {

                dto.setOverallScore(savedEvaluation.get().getOverallScore());

                String evaluationJson =
                        savedEvaluation.get().getEvaluationDetails();

                if (evaluationJson != null && !evaluationJson.isBlank()) {

                    try {
                        CandidateEvaluationDto evaluationDto =
                                objectMapper.readValue(
                                        evaluationJson,
                                        CandidateEvaluationDto.class
                                );

                        dto.setAiEvaluation(evaluationDto);

                    } catch (Exception e) {
                        throw new RuntimeException(
                                "Unable to read candidate AI evaluation report",
                                e
                        );
                    }
                }
            }
        }

        return Optional.of(dto);
    }

    public List<TopCandidateDto> getTopCandidatesByCategory(
            String category, int limit) {

        return getAllCandidatesForList().stream()
                .filter(candidate ->
                        candidate.getOverallScore() != null
                        && "COMPLETED".equals(candidate.getClassificationStatus())
                        && candidate.getCategory() != null
                        && candidate.getCategory().equalsIgnoreCase(category)
                )
                .sorted((a, b) ->
                        b.getOverallScore().compareTo(a.getOverallScore())
                )
                .limit(limit)
                .map(candidate -> {

                    TopCandidateDto dto = new TopCandidateDto();

                    dto.setId(candidate.getId());
                    dto.setName(candidate.getName());
                    dto.setEmail(candidate.getEmail());
                    dto.setCategory(candidate.getCategory());
                    dto.setMatchScore(candidate.getMatchScore());
                    dto.setOverallScore(candidate.getOverallScore());
                    dto.setSkills(candidate.getSkills());

                    return dto;
                })
                .collect(Collectors.toList());
    }

    public List<CandidateListDto> getCandidatesByLocation(String location) {

        return getAllCandidatesForList().stream()
                .filter(candidate ->
                        candidate.getLocation() != null
                        && candidate.getLocation()
                                .toLowerCase()
                                .contains(location.trim().toLowerCase())
                )
                .collect(Collectors.toList());
    }
}
