
package resume_screening.controller;

import java.io.File;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import resume_screening.entity.Resume;
import resume_screening.repository.ResumeRepository;
import resume_screening.service.ResumeClassificationService;
import resume_screening.service.PythonResumeClient;

@RestController
@RequestMapping("/test-extraction")
public class ResumeExtractionTestController {

    private final PythonResumeClient pythonResumeClient;
    private final ResumeClassificationService classificationService;
    private final ResumeRepository resumeRepository;

    public ResumeExtractionTestController(
            PythonResumeClient pythonResumeClient,
            ResumeClassificationService classificationService,
            ResumeRepository resumeRepository) {

        this.pythonResumeClient = pythonResumeClient;
        this.classificationService = classificationService;
        this.resumeRepository = resumeRepository;
    }

    @PostMapping("/{resumeId}")
    public ResponseEntity<?> testExtraction(@PathVariable Long resumeId) {

        try {
            Resume resume = resumeRepository.findById(resumeId)
                    .orElseThrow(() -> new RuntimeException(
                            "Resume not found with ID: " + resumeId));

            File resumeFile = new File(resume.getFilePath());

            if (!resumeFile.exists()) {
                return ResponseEntity.badRequest()
                        .body("Resume file not found on disk.");
            }

            var processed = pythonResumeClient.processResume(
                    new FileSystemResource(resumeFile));
            if (processed == null || !processed.isSuccess()) {
                return ResponseEntity.internalServerError()
                        .body("Python processor returned no extraction data.");
            }

            Map<String, Object> details = new java.util.LinkedHashMap<>();
            details.put("name", processed.getName());
            details.put("email", processed.getEmail());
            details.put("phone", processed.getPhone());
            details.put("location", processed.getLocation());
            details.put("skills", processed.getSkills());
            details.put("education", processed.getEducation());
            details.put("experience", processed.getExperience());
            details.put("projects", processed.getProjects());

            @SuppressWarnings("unchecked")
            List<String> skills =
                    (List<String>) details.get("skills");

            Map<String, Object> classification =
                    classificationService.classifySkills(skills);

            details.putAll(classification);

            return ResponseEntity.ok(details);

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body("Processing failed: " + e.getMessage());

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Unexpected error: " + e.getMessage());
        }
    }
}
