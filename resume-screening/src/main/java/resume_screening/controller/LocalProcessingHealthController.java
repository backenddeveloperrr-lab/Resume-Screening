
package resume_screening.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import resume_screening.service.PythonResumeClient;

@RestController
public class LocalProcessingHealthController {

    private final PythonResumeClient pythonResumeClient;

    public LocalProcessingHealthController(PythonResumeClient pythonResumeClient) {
        this.pythonResumeClient = pythonResumeClient;
    }

    @GetMapping("/ai/test")
    public Map<String, String> testGroqConnection() {
        return pythonResumeClient.health();
    }
}

