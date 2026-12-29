package resume_screening.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import resume_screening.entity.CandidateSkill;
import resume_screening.service.CandidateSkillService;

@RestController
@RequestMapping("/candidate-skills")
@CrossOrigin(origins = "*")
public class CandidateSkillController {

    private final CandidateSkillService candidateSkillService;

    public CandidateSkillController(CandidateSkillService candidateSkillService) {
        this.candidateSkillService = candidateSkillService;
    }

    @GetMapping
    public List<CandidateSkill> getAllCandidateSkills() {
        return candidateSkillService.getAllCandidateSkills();
    }

    @PostMapping
    public CandidateSkill saveCandidateSkill(@RequestBody CandidateSkill candidateSkill) {
        return candidateSkillService.saveCandidateSkill(candidateSkill);
    }
}