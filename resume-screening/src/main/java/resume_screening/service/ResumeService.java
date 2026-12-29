
package resume_screening.service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import resume_screening.entity.Resume;
import resume_screening.repository.ResumeRepository;

@Service
public class ResumeService {

    private final ResumeRepository resumeRepository;

    private final Path uploadDirectory =
            Paths.get("uploads").toAbsolutePath().normalize();

    public ResumeService(ResumeRepository resumeRepository) {
        this.resumeRepository = resumeRepository;
    }

    public List<Resume> getAllResumes() {
        return resumeRepository.findAll();
    }

    public Resume saveResume(Resume resume) {
        return resumeRepository.save(resume);
    }

    public List<Resume> uploadResumes(List<MultipartFile> files)
            throws IOException {

        Files.createDirectories(uploadDirectory);

        List<Resume> uploadedResumes = new ArrayList<>();

        for (MultipartFile file : files) {

            if (file == null || file.isEmpty()) {
                continue;
            }

            String originalName = Path.of(
                    file.getOriginalFilename() == null
                            ? "resume"
                            : file.getOriginalFilename()
            ).getFileName().toString();

            String extension = originalName.contains(".")
                    ? originalName.substring(
                            originalName.lastIndexOf("."))
                            .toLowerCase()
                    : "";

            if (!List.of(".pdf", ".doc", ".docx")
                    .contains(extension)) {
                throw new IllegalArgumentException(
                        "Unsupported file format: " + originalName);
            }

            String storedName = System.currentTimeMillis()
                    + "_" + java.util.UUID.randomUUID()
                    + extension;

            Path destination = uploadDirectory.resolve(storedName);

            file.transferTo(destination.toFile());

            Resume resume = new Resume();

            resume.setFileName(originalName);
            resume.setFilePath(destination.toString());
            resume.setFileType(extension);
            resume.setUploadedAt(LocalDateTime.now());
            resume.setProcessingStatus(
                    Resume.ProcessingStatus.PROCESSING);

            uploadedResumes.add(
                    resumeRepository.save(resume));
        }

        return uploadedResumes;
    }
}
