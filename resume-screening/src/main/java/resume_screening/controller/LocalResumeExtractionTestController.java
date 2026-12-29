
package resume_screening.controller;

import java.util.Map;
import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import resume_screening.service.PythonResumeClient;

@RestController
@RequestMapping("/ai")
public class LocalResumeExtractionTestController {

    private final PythonResumeClient pythonResumeClient;

    public LocalResumeExtractionTestController(
            PythonResumeClient pythonResumeClient) {
        this.pythonResumeClient = pythonResumeClient;
    }

    @PostMapping(
        value = "/extract-test",
        consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, Object> extractResume(
            @RequestBody Map<String, String> request) throws IOException {

        String resumeText = request.get("resumeText");
        return pythonResumeClient.processResumeText(resumeText);
    }
}

