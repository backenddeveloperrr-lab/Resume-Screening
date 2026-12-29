package resume_screening.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import resume_screening.entity.ScreeningResult;
import resume_screening.service.ScreeningResultService;

@RestController
@RequestMapping("/screening-results")
@CrossOrigin(origins = "*")
public class ScreeningResultController {

    private final ScreeningResultService screeningResultService;

    public ScreeningResultController(ScreeningResultService screeningResultService) {
        this.screeningResultService = screeningResultService;
    }

    @GetMapping
    public List<ScreeningResult> getAllResults() {
        return screeningResultService.getAllResults();
    }

    @PostMapping
    public ScreeningResult saveResult(@RequestBody ScreeningResult result) {
        return screeningResultService.saveResult(result);
    }
}