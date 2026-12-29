
package resume_screening.controller;

import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import resume_screening.dto.ResumeProcessingResponse;
import resume_screening.service.ResumeProcessingService;

@RestController
@RequestMapping("/resumes")
@CrossOrigin(origins = "*")
public class ResumeProcessingController {

    private final ResumeProcessingService processingService;

    public ResumeProcessingController(
            ResumeProcessingService processingService) {
        this.processingService = processingService;
    }

    @PostMapping("/{resumeId}/process")
    public ResponseEntity<?> processResume(@PathVariable Long resumeId) {

        try {
            ResumeProcessingResponse response =
                    processingService.processResume(resumeId);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body("Error reading resume file: " + e.getMessage());

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body("Resume processing failed: " + e.getMessage());
        }
    }
}
