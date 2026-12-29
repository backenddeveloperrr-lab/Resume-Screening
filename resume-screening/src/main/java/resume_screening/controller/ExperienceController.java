package resume_screening.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import resume_screening.entity.Experience;
import resume_screening.service.ExperienceService;

@RestController
@RequestMapping("/experience")
@CrossOrigin(origins = "*")
public class ExperienceController {

    private final ExperienceService experienceService;

    public ExperienceController(ExperienceService experienceService) {
        this.experienceService = experienceService;
    }

    @GetMapping
    public List<Experience> getAllExperience() {
        return experienceService.getAllExperience();
    }

    @PostMapping
    public Experience saveExperience(@RequestBody Experience experience) {
        return experienceService.saveExperience(experience);
    }
}