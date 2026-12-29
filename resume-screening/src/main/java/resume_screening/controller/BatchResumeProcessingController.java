
package resume_screening.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import resume_screening.service.BatchResumeProcessingService;

@RestController
@RequestMapping("/resumes")
@CrossOrigin(origins = "*")
public class BatchResumeProcessingController {

    private final BatchResumeProcessingService batchService;

    public BatchResumeProcessingController(
            BatchResumeProcessingService batchService) {
        this.batchService = batchService;
    }

    @PostMapping("/process-batch/{batchId}")
    public ResponseEntity<?> processBatch(
            @PathVariable Long batchId) {

        try {
            Map<String, Object> result =
                    batchService.processBatch(batchId);

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Batch processing failed: " + e.getMessage());
        }
    }
}
