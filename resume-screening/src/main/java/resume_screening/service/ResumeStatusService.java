package resume_screening.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import resume_screening.entity.Resume;
import resume_screening.repository.ResumeRepository;

@Service
public class ResumeStatusService {

    private final ResumeRepository resumeRepository;

    public ResumeStatusService(ResumeRepository resumeRepository) {
        this.resumeRepository = resumeRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateStatus(Long resumeId, Resume.ProcessingStatus status) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new IllegalStateException(
                        "Resume not found with ID: " + resumeId));
        resume.setProcessingStatus(status);
        resumeRepository.save(resume);
    }
}

