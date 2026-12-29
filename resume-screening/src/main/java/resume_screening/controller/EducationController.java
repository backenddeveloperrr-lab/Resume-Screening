package resume_screening.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import resume_screening.entity.Education;
import resume_screening.service.EducationService;

@RestController
@RequestMapping("/education")
@CrossOrigin(origins = "*")
public class EducationController {

    private final EducationService educationService;

    public EducationController(EducationService educationService) {
        this.educationService = educationService;
    }

    @GetMapping
    public List<Education> getAllEducation() {
        return educationService.getAllEducation();
    }

    @PostMapping
    public Education saveEducation(@RequestBody Education education) {
        return educationService.saveEducation(education);
    }
}