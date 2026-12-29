
package resume_screening.service;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.core.io.FileSystemResource;

import resume_screening.dto.CandidateEvaluationDto;
import resume_screening.dto.ResumeExtractionDto;
import resume_screening.dto.ResumeProcessingResponse;
import resume_screening.entity.Candidate;
import resume_screening.entity.CandidateEvaluation;
import resume_screening.entity.Category;
import resume_screening.entity.Resume;
import resume_screening.repository.CandidateEvaluationRepository;
import resume_screening.repository.CandidateRepository;
import resume_screening.repository.CategoryRepository;
import resume_screening.repository.ResumeRepository;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ResumeProcessingService {

    private final ResumeRepository resumeRepository;
    private final CandidateRepository candidateRepository;
    private final CategoryRepository categoryRepository;
    private final CandidateEvaluationRepository evaluationRepository;

    private final PythonResumeClient pythonResumeClient;
    private final CandidateScoreCalculationService scoreCalculationService;

    private final JsonMapper objectMapper;

    public ResumeProcessingService(
            ResumeRepository resumeRepository,
            CandidateRepository candidateRepository,
            CategoryRepository categoryRepository,
            CandidateEvaluationRepository evaluationRepository,
            PythonResumeClient pythonResumeClient,
            CandidateScoreCalculationService scoreCalculationService,
            JsonMapper objectMapper) {

        this.resumeRepository = resumeRepository;
        this.candidateRepository = candidateRepository;
        this.categoryRepository = categoryRepository;
        this.evaluationRepository = evaluationRepository;
        this.pythonResumeClient = pythonResumeClient;
        this.scoreCalculationService = scoreCalculationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ResumeProcessingResponse processResume(Long resumeId)
            throws IOException {

        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Resume not found with ID: " + resumeId));

        File file = new File(resume.getFilePath());

        if (!file.exists()) {
            throw new RuntimeException(
                    "Resume file not found on disk.");
        }

        resume.setProcessingStatus(
                Resume.ProcessingStatus.PROCESSING);
        resumeRepository.save(resume);

        try {
            ResumeProcessingResponse pythonResult =
                    pythonResumeClient.processResume(new FileSystemResource(file));
            if (pythonResult == null || !pythonResult.isSuccess()) {
                throw new IllegalStateException("Python resume processor returned no successful result.");
            }

            ResumeExtractionDto extractedData = new ResumeExtractionDto();
            extractedData.setName(pythonResult.getName());
            extractedData.setEmail(pythonResult.getEmail());
            extractedData.setPhone(pythonResult.getPhone());
            extractedData.setLocation(pythonResult.getLocation());
            extractedData.setSkills(pythonResult.getSkills());
            extractedData.setEducation(pythonResult.getEducation());
            extractedData.setExperience(pythonResult.getExperience());
            extractedData.setProjects(pythonResult.getProjects());
            extractedData.setCertifications(pythonResult.getCertifications());
            extractedData.setAchievements(pythonResult.getAchievements());

            CandidateEvaluationDto evaluation = pythonResult.getEvaluation();
            if (evaluation == null) {
                throw new IllegalStateException("Python resume processor returned no evaluation.");
            }

            // Calculate final score in Java using the existing fixed weights.
            evaluation =
                    scoreCalculationService.calculateFinalScore(
                            evaluation);

            // STEP 5: Find or create candidate.
            Candidate candidate = findOrCreateCandidate(
                    extractedData);

            // STEP 6: Find or create primary category.
            String primaryDomain = evaluation.getPrimaryDomain();
            System.out.println("Primary Domain: " + primaryDomain);

            if (primaryDomain == null || primaryDomain.isBlank()
                    || !java.util.Set.of("Data Science", "Data Analytics", "MERN Stack Developer",
                            "Java Full Stack Developer", "Python Full Stack Developer",
                            "Azure Cloud Developer", "AWS Cloud Developer").contains(primaryDomain)) {
                primaryDomain = null;
                candidate.setCategory(null);
            } else {

                Category category = categoryRepository
                        .findByCategoryName(primaryDomain)
                        .orElse(null);

                if (category == null) {

                    category = new Category();

                    category.setCategoryName(primaryDomain);

                    category = categoryRepository.save(category);
                }

                candidate.setCategory(category);
            }

            candidateRepository.save(candidate);

            // STEP 7: Link candidate with resume.
            resume.setCandidate(candidate);

            // STEP 8: Save complete evaluation.
            CandidateEvaluation savedEvaluation =
                    evaluationRepository
                            .findByResume_Id(resumeId)
                            .orElseGet(CandidateEvaluation::new);

            savedEvaluation.setResume(resume);
            savedEvaluation.setOverallScore(
                    evaluation.getOverallScore());
            savedEvaluation.setEvaluationConfidence(
                    evaluation.getEvaluationConfidence());
            savedEvaluation.setEvidenceCoverage(
                    evaluation.getEvidenceCoverage());
            savedEvaluation.setPrimaryDomain(primaryDomain);
            savedEvaluation.setSecondaryDomain(
                    evaluation.getSecondaryDomain());
            savedEvaluation.setEvaluationDetails(
                    objectMapper.writeValueAsString(evaluation));
            savedEvaluation.setEvaluatedAt(LocalDateTime.now());

            evaluationRepository.save(savedEvaluation);

            resume.setProcessingStatus(
                    Resume.ProcessingStatus.COMPLETED);

            resumeRepository.save(resume);

            // STEP 9: Prepare response for React.
            return buildResponse(
                    candidate,
                    extractedData,
                    evaluation,
                    primaryDomain);

        } catch (Exception e) {

            resume.setProcessingStatus(
                    Resume.ProcessingStatus.FAILED);
            resumeRepository.save(resume);

            throw new RuntimeException(
                    "Resume processing failed: "
                            + e.getMessage(), e);
        }
    }

    private Candidate findOrCreateCandidate(
            ResumeExtractionDto data) {

        Candidate candidate = null;

        if (data.getEmail() != null
                && !data.getEmail().isBlank()) {

            candidate = candidateRepository
                    .findByEmail(data.getEmail())
                    .orElse(null);
        }

        if (candidate == null) {
            candidate = new Candidate();
        }

        candidate.setName(data.getName());
        candidate.setEmail(data.getEmail());
        candidate.setPhone(data.getPhone());
        candidate.setLocation(data.getLocation());

        return candidateRepository.save(candidate);
    }

    private ResumeProcessingResponse buildResponse(
            Candidate candidate,
            ResumeExtractionDto data,
            CandidateEvaluationDto evaluation,
            String primaryDomain) {

        ResumeProcessingResponse response =
                new ResumeProcessingResponse();

        response.setSuccess(true);
        response.setCandidateId(candidate.getId());

        response.setName(data.getName());
        response.setEmail(data.getEmail());
        response.setPhone(data.getPhone());
        response.setLocation(data.getLocation());

        response.setEducation(data.getEducation());
        response.setExperience(data.getExperience());
        response.setProjects(data.getProjects());
        response.setSkills(data.getSkills());
        response.setCertifications(data.getCertifications());
        response.setAchievements(data.getAchievements());

        response.setPrimaryCategory(primaryDomain);
        response.setClassificationStatus(primaryDomain == null ? "NEEDS_REVIEW" : "COMPLETED");

        response.setOverallScore(evaluation.getOverallScore());
        response.setEvaluationConfidence(
                evaluation.getEvaluationConfidence());
        response.setEvidenceCoverage(
                evaluation.getEvidenceCoverage());
        response.setPrimaryDomain(primaryDomain);

        response.setEvaluation(evaluation);

        return response;
    }
}
