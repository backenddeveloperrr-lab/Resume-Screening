
package resume_screening.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import resume_screening.entity.Resume;
import resume_screening.entity.ResumeBatch;
import resume_screening.repository.ResumeRepository;
import resume_screening.repository.ResumeBatchRepository;

@Service
public class ResumeUploadService {

    private final FileStorageService fileStorageService;
    private final ResumeRepository resumeRepository;
    private final ResumeBatchRepository resumeBatchRepository;

    public ResumeUploadService(
            FileStorageService fileStorageService,
            ResumeRepository resumeRepository,
            ResumeBatchRepository resumeBatchRepository) {

        this.fileStorageService = fileStorageService;
        this.resumeRepository = resumeRepository;
        this.resumeBatchRepository = resumeBatchRepository;
    }

    @Transactional
    public List<Resume> uploadResumes(List<MultipartFile> files) {

        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select at least one resume");
        }

        if (files.size() > 100) {
            throw new IllegalArgumentException(
                    "Maximum 100 resumes allowed per upload");
        }

        for (MultipartFile file : files) {
            fileStorageService.validateFile(file);
        }

        LocalDateTime uploadTime = LocalDateTime.now();

        // STEP 1: Create a new batch
        ResumeBatch batch = new ResumeBatch();

        batch.setBatchName(
                "Batch-" + uploadTime.format(
                        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
                )
        );

        batch.setUploadedAt(uploadTime);
        batch.setTotalResumes(files.size());
        batch.setSuccessful(0);
        batch.setFailed(0);
        batch.setStatus(ResumeBatch.BatchStatus.UPLOADED);
        batch = resumeBatchRepository.save(batch);

        // STEP 2: Upload resumes and connect them to the batch
        List<Resume> uploadedResumes = new ArrayList<>();

        for (MultipartFile file : files) {

            String filePath = fileStorageService.storeFile(file);

            Resume resume = new Resume();

            resume.setFileName(file.getOriginalFilename());
            resume.setFilePath(filePath);
            resume.setFileType(file.getContentType());
            resume.setUploadedAt(uploadTime);

            resume.setProcessingStatus(
                    Resume.ProcessingStatus.PROCESSING
            );

            resume.setBatch(batch);

            uploadedResumes.add(resumeRepository.save(resume));
        }

        return uploadedResumes;
    }
}
