
package resume_screening.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import resume_screening.entity.Resume;
import resume_screening.repository.ResumeRepository;

@RestController
@RequestMapping("/candidates")
@CrossOrigin(
	    origins = "*",
	    exposedHeaders = "Content-Disposition"
	)public class CandidateResumeDownloadController {

    private final ResumeRepository resumeRepository;

    public CandidateResumeDownloadController(
            ResumeRepository resumeRepository) {
        this.resumeRepository = resumeRepository;
    }

    @GetMapping("/{candidateId}/resume")
    public ResponseEntity<?> downloadResume(
            @PathVariable Long candidateId) {

        try {
            Optional<Resume> resumeOptional =
                    resumeRepository
                    .findFirstByCandidate_IdOrderByUploadedAtDesc(
                            candidateId
                    );

            if (resumeOptional.isEmpty()) {
                return ResponseEntity.notFound().build();
            }

            Resume resume = resumeOptional.get();

            Path filePath = Path.of(resume.getFilePath())
                    .toAbsolutePath()
                    .normalize();

            if (!Files.exists(filePath) ||
                    !Files.isRegularFile(filePath)) {
                return ResponseEntity.notFound().build();
            }

            Resource resource = new UrlResource(
                    filePath.toUri()
            );

            String fileName = resume.getFileName();

            ContentDisposition contentDisposition =
                    ContentDisposition.attachment()
                    .filename(fileName)
                    .build();

            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;

            if (resume.getFileType() != null) {
                try {
                    mediaType = MediaType.parseMediaType(
                            resume.getFileType()
                    );
                } catch (Exception ignored) {
                    // Use default media type
                }
            }

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .contentLength(Files.size(filePath))
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            contentDisposition.toString()
                    )
                    .body(resource);

        } catch (IOException | RuntimeException e) {
            return ResponseEntity.internalServerError()
                    .body("Unable to download resume.");
        }
    }
}
