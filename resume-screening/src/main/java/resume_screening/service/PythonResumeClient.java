
package resume_screening.service;

import java.io.IOException;
import java.util.Map;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import resume_screening.dto.ResumeProcessingResponse;

@Service
public class PythonResumeClient {

    private final RestClient pythonRestClient;

    public PythonResumeClient(RestClient pythonRestClient) {
        this.pythonRestClient = pythonRestClient;
    }

    public ResumeProcessingResponse processResume(Resource resumeFile)
            throws IOException {
        return processResume(resumeFile, null);
    }

    public ResumeProcessingResponse processResume(
            Resource resumeFile, String jobDescription) throws IOException {

        String filename = resumeFile.getFilename();
        byte[] content = resumeFile.getInputStream().readAllBytes();

        return pythonRestClient.post()
                .uri(uriBuilder -> {
                    uriBuilder.path("/api/resumes/process-file")
                            .queryParam("filename", filename);
                    if (jobDescription != null && !jobDescription.isBlank()) {
                        uriBuilder.queryParam("job_description", jobDescription);
                    }
                    return uriBuilder.build();
                })
                .contentType(filename.toLowerCase().endsWith(".pdf")
                        ? MediaType.APPLICATION_PDF
                        : MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(content.length)
                .body(content)
                .retrieve()
                .body(ResumeProcessingResponse.class);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> processResumeText(String resumeText)
            throws IOException {
        byte[] content = resumeText.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return pythonRestClient.post()
                .uri("/api/resumes/process-text-plain")
                .contentType(MediaType.TEXT_PLAIN)
                .contentLength(content.length)
                .body(content)
                .retrieve()
                .body(Map.class);
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> extractResumeText(Resource resumeFile)
            throws IOException {
        String filename = resumeFile.getFilename();
        byte[] content = resumeFile.getInputStream().readAllBytes();
        return pythonRestClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/resumes/extract-file")
                        .queryParam("filename", filename)
                        .build())
                .contentType(filename.toLowerCase().endsWith(".pdf")
                        ? MediaType.APPLICATION_PDF
                        : MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(content.length)
                .body(content)
                .retrieve()
                .body(Map.class);
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> health() {
        return pythonRestClient.get()
                .uri("/health")
                .retrieve()
                .body(Map.class);
    }

}
