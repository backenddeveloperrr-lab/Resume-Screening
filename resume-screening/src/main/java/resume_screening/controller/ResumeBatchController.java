
package resume_screening.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import resume_screening.entity.ResumeBatch;
import resume_screening.entity.Resume;
import resume_screening.repository.ResumeBatchRepository;
import resume_screening.repository.ResumeRepository;
import resume_screening.service.HistoryStatusMapper;

@RestController
@RequestMapping("/batches")
@CrossOrigin(origins = "*")
public class ResumeBatchController {

    private final ResumeBatchRepository batchRepository;
    private final ResumeRepository resumeRepository;

    public ResumeBatchController(
            ResumeBatchRepository batchRepository,
            ResumeRepository resumeRepository) {

        this.batchRepository = batchRepository;
        this.resumeRepository = resumeRepository;
    }

    // Get all upload batches
    @GetMapping
    public List<Map<String, Object>> getAllBatches() {

        return batchRepository.findAll()
                .stream()
                .map(this::convertBatch)
                .toList();
    }

    // Get one batch
    @GetMapping("/{id}")
    public ResponseEntity<?> getBatch(@PathVariable Long id) {

        return batchRepository.findById(id)
                .map(batch -> ResponseEntity.ok(convertBatch(batch)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Get resumes belonging to one batch
    @GetMapping("/{id}/resumes")
    public ResponseEntity<?> getBatchResumes(@PathVariable Long id) {

        if (!batchRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        List<Map<String, Object>> resumes =
                resumeRepository.findByBatch_IdOrderByUploadedAtAsc(id)
                        .stream()
                        .map(this::convertResume)
                        .toList();

        return ResponseEntity.ok(resumes);
    }

    private Map<String, Object> convertBatch(ResumeBatch batch) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("id", batch.getId());
        data.put("batchName", batch.getBatchName());
        data.put("uploadedAt", batch.getUploadedAt());
        data.put("totalResumes", batch.getTotalResumes());
        data.put("successful", batch.getSuccessful());
        data.put("failed", batch.getFailed());
        data.put("status", HistoryStatusMapper.toBatchStatus(batch.getStatus()));

        return data;
    }

    private Map<String, Object> convertResume(Resume resume) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("id", resume.getId());
        data.put("fileName", resume.getFileName());
        data.put("fileType", resume.getFileType());
        data.put("uploadedAt", resume.getUploadedAt());
        data.put("processingStatus", HistoryStatusMapper.toResumeStatus(resume.getProcessingStatus()));

        if (resume.getCandidate() != null) {
            data.put("candidateId", resume.getCandidate().getId());
            data.put("candidateName", resume.getCandidate().getName());
        }

        return data;
    }
}
