
package resume_screening.service;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.core.io.FileSystemResource;

import resume_screening.dto.EducationDto;
import resume_screening.dto.ExperienceDto;
import resume_screening.dto.ProjectDto;
import resume_screening.dto.CandidateEvaluationDto;
import resume_screening.dto.ResumeProcessingResponse;

import resume_screening.entity.Candidate;
import resume_screening.entity.CandidateEvaluation;
import resume_screening.entity.CandidateSkill;
import resume_screening.entity.Category;
import resume_screening.entity.Education;
import resume_screening.entity.Experience;
import resume_screening.entity.Project;
import resume_screening.entity.Resume;
import resume_screening.entity.ResumeBatch;
import resume_screening.entity.ScreeningResult;
import resume_screening.entity.Skill;

import resume_screening.repository.CandidateRepository;
import resume_screening.repository.CandidateSkillRepository;
import resume_screening.repository.CategoryRepository;
import resume_screening.repository.EducationRepository;
import resume_screening.repository.ExperienceRepository;
import resume_screening.repository.ProjectRepository;
import resume_screening.repository.ResumeRepository;
import resume_screening.repository.ResumeBatchRepository;
import resume_screening.repository.ScreeningResultRepository;
import resume_screening.repository.SkillRepository;
import resume_screening.repository.CandidateEvaluationRepository;

import tools.jackson.databind.json.JsonMapper;

@Service
public class BatchResumeProcessingService {

    private final ResumeRepository resumeRepository;
    private final ResumeBatchRepository resumeBatchRepository;
    private final CandidateRepository candidateRepository;
    private final CandidateSkillRepository candidateSkillRepository;
    private final CategoryRepository categoryRepository;
    private final SkillRepository skillRepository;

    private final EducationRepository educationRepository;
    private final ExperienceRepository experienceRepository;
    private final ProjectRepository projectRepository;
    private final ScreeningResultRepository screeningResultRepository;
    private final CandidateEvaluationRepository candidateEvaluationRepository;

    private final ResumeClassificationService classificationService;
    private final PythonResumeClient pythonResumeClient;
    private final CandidateEvaluationService candidateEvaluationService;
    private final JsonMapper objectMapper;

    private final TransactionTemplate transactionTemplate;

    public BatchResumeProcessingService(
            ResumeRepository resumeRepository,
            ResumeBatchRepository resumeBatchRepository,
            CandidateRepository candidateRepository,
            CandidateSkillRepository candidateSkillRepository,
            CategoryRepository categoryRepository,
            SkillRepository skillRepository,
            EducationRepository educationRepository,
            ExperienceRepository experienceRepository,
            ProjectRepository projectRepository,
            ScreeningResultRepository screeningResultRepository,
            CandidateEvaluationRepository candidateEvaluationRepository,
            ResumeClassificationService classificationService,
            PythonResumeClient pythonResumeClient,
            CandidateEvaluationService candidateEvaluationService,
            JsonMapper objectMapper,
            PlatformTransactionManager transactionManager) {

        this.resumeRepository = resumeRepository;
        this.resumeBatchRepository = resumeBatchRepository;
        this.candidateRepository = candidateRepository;
        this.candidateSkillRepository = candidateSkillRepository;
        this.categoryRepository = categoryRepository;
        this.skillRepository = skillRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.projectRepository = projectRepository;
        this.screeningResultRepository = screeningResultRepository;
        this.candidateEvaluationRepository = candidateEvaluationRepository;
        this.classificationService = classificationService;
        this.pythonResumeClient = pythonResumeClient;
        this.candidateEvaluationService = candidateEvaluationService;
        this.objectMapper = objectMapper;

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    public Map<String, Object> processBatch(Long batchId) {

        ResumeBatch batch = resumeBatchRepository.findById(batchId)
                .orElseThrow(() ->
                        new RuntimeException("Batch not found: " + batchId));

        if (batch.getStatus() != ResumeBatch.BatchStatus.UPLOADED) {
            throw new IllegalStateException(
                    "This batch has already been processed or processing has started.");
        }

        List<Resume> resumes =
                resumeRepository.findByBatch_IdOrderByUploadedAtAsc(batchId);

        if (resumes.isEmpty()) {
            throw new IllegalStateException("No resumes found in this batch.");
        }

        batch.setStatus(ResumeBatch.BatchStatus.PROCESSING);
        resumeBatchRepository.save(batch);

        int successful = 0;
        int failed = 0;

        List<Map<String, Object>> results = new ArrayList<>();

        for (Resume resume : resumes) {

            Map<String, Object> result = new LinkedHashMap<>();

            try {

                resume.setProcessingStatus(
                        Resume.ProcessingStatus.PROCESSING);

                resumeRepository.save(resume);

                File file = new File(resume.getFilePath());

                if (!file.exists()) {
                    throw new RuntimeException(
                            "Resume file not found on disk.");
                }

                ResumeProcessingResponse pythonResult =
                        pythonResumeClient.processResume(
                                new FileSystemResource(file));

                if (pythonResult == null || !pythonResult.isSuccess()) {
                    throw new IllegalStateException(
                            "Python resume processor returned no successful result.");
                }

                Map<String, Object> details = new LinkedHashMap<>();

                details.put("name", pythonResult.getName());
                details.put("email", pythonResult.getEmail());
                details.put("phone", pythonResult.getPhone());
                details.put("location", pythonResult.getLocation());
                details.put("skills", pythonResult.getSkills());
                details.put("education", pythonResult.getEducation());
                details.put("experience", pythonResult.getExperience());
                details.put("projects", pythonResult.getProjects());
                details.put("certifications", pythonResult.getCertifications());
                details.put("achievements", pythonResult.getAchievements());

                @SuppressWarnings("unchecked")
                List<String> skills =
                        (List<String>) details.get("skills");

                Map<String, Object> classification =
                        classificationService.classifySkills(skills);

                String pythonDomain = pythonResult.getPrimaryDomain();

                if (pythonDomain == null || pythonDomain.isBlank()) {
                    pythonDomain = pythonResult.getPrimaryCategory();
                }

                if (pythonDomain != null && List.of(
                        "Data Science",
                        "Data Analytics",
                        "MERN Stack Developer",
                        "Java Full Stack Developer",
                        "Python Full Stack Developer",
                        "Azure Cloud Developer",
                        "AWS Cloud Developer"
                ).contains(pythonDomain)) {

                    String skillBasedDomain =
                            (String) classification.get("primaryCategory");

                    classification.put("primaryCategory", pythonDomain);
                    classification.put("classificationStatus", "COMPLETED");

                    if (!pythonDomain.equals(skillBasedDomain)) {
                        classification.put("matchScore", null);
                        classification.put("matchedSkills", List.of());
                    }
                }

                details.putAll(classification);

                CandidateEvaluationDto rawEvaluation =
                        pythonResult.getEvaluation();

                if (rawEvaluation == null) {
                    throw new IllegalStateException(
                            "Python resume processor returned no evaluation.");
                }

                final CandidateEvaluationDto evaluation =
                        candidateEvaluationService.calculateFinalScore(
                                rawEvaluation);

                final String evaluationJson =
                        objectMapper.writeValueAsString(evaluation);

                @SuppressWarnings("unchecked")
                List<EducationDto> educationList =
                        (List<EducationDto>) details.get("education");

                @SuppressWarnings("unchecked")
                List<ExperienceDto> experienceList =
                        (List<ExperienceDto>) details.get("experience");

                @SuppressWarnings("unchecked")
                List<ProjectDto> projectList =
                        (List<ProjectDto>) details.get("projects");

                Long candidateId = transactionTemplate.execute(
                        transactionStatus -> {

                            Resume currentResume =
                                    resumeRepository.findById(resume.getId())
                                            .orElseThrow(() ->
                                                    new RuntimeException(
                                                            "Resume not found"));

                            Candidate candidate = saveCandidate(details);

                            deletePreviousRecords(candidate.getId());

                            saveCandidateSkills(candidate, skills);
                            saveEducation(candidate, educationList);
                            saveExperience(candidate, experienceList);
                            saveProjects(candidate, projectList);
                            saveScreeningResult(candidate, details);

                            currentResume.setCandidate(candidate);

                            currentResume.setProcessingStatus(
                                    Resume.ProcessingStatus.COMPLETED);

                            currentResume =
                                    resumeRepository.save(currentResume);

                            CandidateEvaluation savedEvaluation =
                                    candidateEvaluationRepository
                                            .findByResume_Id(currentResume.getId())
                                            .orElseGet(CandidateEvaluation::new);

                            savedEvaluation.setResume(currentResume);

                            savedEvaluation.setOverallScore(
                                    evaluation.getOverallScore());

                            savedEvaluation.setEvaluationConfidence(
                                    evaluation.getEvaluationConfidence());

                            savedEvaluation.setEvidenceCoverage(
                                    evaluation.getEvidenceCoverage());

                            savedEvaluation.setPrimaryDomain(
                                    evaluation.getPrimaryDomain());

                            savedEvaluation.setSecondaryDomain(
                                    evaluation.getSecondaryDomain());

                            savedEvaluation.setEvaluationDetails(
                                    evaluationJson);

                            savedEvaluation.setEvaluatedAt(
                                    LocalDateTime.now());

                            candidateEvaluationRepository.save(
                                    savedEvaluation);

                            return candidate.getId();
                        });

                successful++;

                result.put("resumeId", resume.getId());
                result.put("candidateId", candidateId);
                result.put("fileName", resume.getFileName());
                result.put("success", true);
                result.put("overallScore", evaluation.getOverallScore());
                result.put("evaluationConfidence",
                        evaluation.getEvaluationConfidence());
                result.put("evidenceCoverage",
                        evaluation.getEvidenceCoverage());

                result.putAll(details);

            } catch (Exception e) {

                e.printStackTrace();

                resume.setProcessingStatus(
                        Resume.ProcessingStatus.FAILED);

                resumeRepository.save(resume);

                failed++;

                result.put("resumeId", resume.getId());
                result.put("fileName", resume.getFileName());
                result.put("success", false);
                result.put("error", e.getMessage());
            }

            results.add(result);
        }

        batch.setSuccessful(successful);
        batch.setFailed(failed);

        if (failed == resumes.size()) {
            batch.setStatus(ResumeBatch.BatchStatus.FAILED);
        } else if (failed > 0) {
            batch.setStatus(
                    ResumeBatch.BatchStatus.PARTIALLY_COMPLETED);
        } else {
            batch.setStatus(ResumeBatch.BatchStatus.COMPLETED);
        }

        resumeBatchRepository.save(batch);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("batchId", batchId);
        response.put("batchName", batch.getBatchName());
        response.put("totalProcessed", successful + failed);
        response.put("successful", successful);
        response.put("failed", failed);
        response.put("batchStatus", batch.getStatus());
        response.put("results", results);

        return response;
    }

    private Candidate saveCandidate(Map<String, Object> details) {

        String email = (String) details.get("email");

        Candidate candidate;

        if (email != null && !email.isBlank()) {
            Optional<Candidate> existing =
                    candidateRepository.findByEmail(email);

            candidate = existing.orElseGet(Candidate::new);
        } else {
            candidate = new Candidate();
        }

        candidate.setName((String) details.get("name"));

        candidate.setEmail(
                email == null || email.isBlank() ? null : email);

        candidate.setPhone((String) details.get("phone"));
        candidate.setLocation((String) details.get("location"));

        String categoryName =
                (String) details.get("primaryCategory");

        if (categoryName != null && !categoryName.isBlank()) {

            Category category = categoryRepository
                    .findByCategoryName(categoryName)
                    .orElseGet(() -> {
                        Category created = new Category();
                        created.setCategoryName(categoryName);
                        created.setDescription(
                                "Approved resume screening domain");
                        return categoryRepository.save(created);
                    });

            candidate.setCategory(category);

        } else {
            candidate.setCategory(null);
        }

        return candidateRepository.save(candidate);
    }

    private void deletePreviousRecords(Long candidateId) {

        educationRepository.deleteByCandidate_Id(candidateId);
        experienceRepository.deleteByCandidate_Id(candidateId);
        projectRepository.deleteByCandidate_Id(candidateId);
        screeningResultRepository.deleteByCandidate_Id(candidateId);
    }

    private void saveCandidateSkills(
            Candidate candidate, List<String> skills) {

        if (skills == null || skills.isEmpty()) {
            return;
        }

        for (String skillName : skills) {

            if (skillName == null || skillName.isBlank()) {
                continue;
            }

            Skill skill = skillRepository
                    .findBySkillName(skillName)
                    .orElseGet(() -> {
                        Skill newSkill = new Skill();
                        newSkill.setSkillName(skillName);
                        return skillRepository.save(newSkill);
                    });

            boolean alreadyLinked =
                    candidateSkillRepository
                            .existsByCandidateIdAndSkillId(
                                    candidate.getId(), skill.getId());

            if (!alreadyLinked) {

                CandidateSkill candidateSkill = new CandidateSkill();

                candidateSkill.setCandidate(candidate);
                candidateSkill.setSkill(skill);

                candidateSkillRepository.save(candidateSkill);
            }
        }
    }

    private void saveEducation(
            Candidate candidate, List<EducationDto> educationList) {

        if (educationList == null || educationList.isEmpty()) {
            return;
        }

        for (EducationDto dto : educationList) {

            if (dto == null) {
                continue;
            }

            Education education = new Education();

            education.setDegree(dto.getDegree());
            education.setBranch(dto.getBranch());
            education.setCollege(dto.getCollege());
            education.setGraduationYear(dto.getGraduationYear());
            education.setPercentageOrCgpa(dto.getPercentageOrCgpa());
            education.setMarksType(dto.getMarksType());
            education.setEducationLevel(dto.getEducationLevel());
            education.setCandidate(candidate);

            educationRepository.save(education);
        }
    }

    private void saveExperience(
            Candidate candidate, List<ExperienceDto> experienceList) {

        if (experienceList == null || experienceList.isEmpty()) {
            return;
        }

        for (ExperienceDto dto : experienceList) {

            if (dto == null) {
                continue;
            }

            Experience experience = new Experience();

            experience.setCompanyName(dto.getCompanyName());
            experience.setJobTitle(dto.getJobTitle());
            experience.setDuration(dto.getDuration());
            experience.setDescription(dto.getDescription());
            experience.setExperienceType(dto.getExperienceType());
            experience.setCandidate(candidate);

            experienceRepository.save(experience);
        }
    }

    private void saveProjects(
            Candidate candidate, List<ProjectDto> projectList) {

        if (projectList == null || projectList.isEmpty()) {
            return;
        }

        for (ProjectDto dto : projectList) {

            if (dto == null) {
                continue;
            }

            Project project = new Project();

            project.setProjectName(dto.getProjectName());

            List<String> technologies = dto.getTechnologies();

            if (technologies != null && !technologies.isEmpty()) {
                project.setTechnologies(
                        String.join(", ", technologies));
            }

            project.setDescription(dto.getDescription());
            project.setRole(dto.getRole());
            project.setCandidate(candidate);

            projectRepository.save(project);
        }
    }

    private void saveScreeningResult(
            Candidate candidate, Map<String, Object> details) {

        String categoryName =
                (String) details.get("primaryCategory");

        Category category = null;

        if (categoryName != null && !categoryName.isBlank()) {
            category = categoryRepository
                    .findByCategoryName(categoryName)
                    .orElseThrow(() -> new RuntimeException(
                            "Category not found: " + categoryName));
        }

        String status = (String) details.get(
                "classificationStatus");

        if (status == null || status.isBlank()) {
            status = "COMPLETED";
        }

        ScreeningResult screeningResult = new ScreeningResult();

        screeningResult.setCandidate(candidate);
        screeningResult.setCategory(category);

        BigDecimal matchScore =
                (BigDecimal) details.get("matchScore");

        screeningResult.setMatchScore(matchScore);
        screeningResult.setClassifiedAt(LocalDateTime.now());

        screeningResult.setClassificationStatus(
                ScreeningResult.ClassificationStatus.valueOf(status));

        screeningResultRepository.save(screeningResult);
    }
}
