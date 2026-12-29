package resume_screening.controller;

import java.io.File;
import java.util.Map;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import resume_screening.dto.ResumeProcessingResponse;
import resume_screening.entity.Resume;
import resume_screening.repository.ResumeRepository;
import resume_screening.service.PythonResumeClient;

@RestController
@RequestMapping("/resumes")
@CrossOrigin(origins = "*")
public class ResumeJobMatchController {

    private final ResumeRepository resumeRepository;
    private final PythonResumeClient pythonResumeClient;

    public ResumeJobMatchController(
            ResumeRepository resumeRepository,
            PythonResumeClient pythonResumeClient) {
        this.resumeRepository = resumeRepository;
        this.pythonResumeClient = pythonResumeClient;
    }

    @PostMapping("/{resumeId}/match")
    public ResponseEntity<?> matchResume(
            @PathVariable Long resumeId,
            @RequestBody JobDescriptionRequest request) {
        if (request == null || request.jobDescription() == null
                || request.jobDescription().isBlank()) {
            return ResponseEntity.badRequest().body("Job description is required.");
        }

        try {
            Resume resume = resumeRepository.findById(resumeId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Resume not found with ID: " + resumeId));
            File file = new File(resume.getFilePath());
            if (!file.isFile()) {
                throw new IllegalArgumentException("Resume file is missing on disk.");
            }

            ResumeProcessingResponse response = pythonResumeClient.processResume(
                    new FileSystemResource(file), request.jobDescription());
            Map<String, Object> match = response == null ? null : response.getJobMatch();
            if (match == null) {
                throw new IllegalStateException("Python service returned no match result.");
            }
            return ResponseEntity.ok(match);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.internalServerError()
                    .body("Resume matching failed: " + exception.getMessage());
        }
    }

    public record JobDescriptionRequest(String jobDescription) {
    }
}

