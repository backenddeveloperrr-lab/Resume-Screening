
package resume_screening.controller;

import java.io.File;
import java.io.IOException;
import java.util.Map;

import org.springframework.core.io.FileSystemResource;
import org.springframework.web.bind.annotation.*;

import resume_screening.entity.Resume;
import resume_screening.repository.ResumeRepository;
import resume_screening.service.PythonResumeClient;

@RestController
@RequestMapping("/test-resume-text")
public class ResumeTextTestController {

    private final ResumeRepository resumeRepository;
    private final PythonResumeClient pythonResumeClient;

    public ResumeTextTestController(
            ResumeRepository resumeRepository,
            PythonResumeClient pythonResumeClient) {

        this.resumeRepository = resumeRepository;
        this.pythonResumeClient = pythonResumeClient;
    }

    @GetMapping("/{resumeId}")
    public String extractText(@PathVariable Long resumeId) throws IOException {

        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() ->
                        new RuntimeException("Resume not found"));

        File file = new File(resume.getFilePath());

        Map<String, String> response = pythonResumeClient.extractResumeText(
                new FileSystemResource(file));
        return response.get("text");
    }
}
