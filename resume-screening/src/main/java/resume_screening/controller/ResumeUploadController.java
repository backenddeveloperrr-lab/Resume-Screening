
package resume_screening.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import resume_screening.entity.Resume;
import resume_screening.service.ResumeUploadService;

@RestController
@RequestMapping("/resumes")
@CrossOrigin(origins = "*")
public class ResumeUploadController {

	private final ResumeUploadService resumeUploadService;

	public ResumeUploadController(ResumeUploadService resumeUploadService) {
		this.resumeUploadService = resumeUploadService;
	}

	@PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> uploadResumes(@RequestParam("files") List<MultipartFile> files) {

		try {
			if (files == null || files.isEmpty()) {
				return ResponseEntity.badRequest().body("Please select at least one resume.");
			}

			if (files.size() > 100) {
				return ResponseEntity.badRequest().body("You can upload a maximum of 100 resumes at a time.");
			}

			List<Resume> uploadedResumes = resumeUploadService.uploadResumes(files);

			Long batchId = uploadedResumes.get(0).getBatch().getId();

			String batchName = uploadedResumes.get(0).getBatch().getBatchName();

			Map<String, Object> response = new LinkedHashMap<>();

			response.put("batchId", batchId);
			response.put("batchName", batchName);
			response.put("totalResumes", uploadedResumes.size());
			response.put("message", "Resumes uploaded successfully.");

			return ResponseEntity.status(HttpStatus.CREATED).body(response);

		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(e.getMessage());

		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Resume upload failed: " + e.getMessage());
		}
	}
}
