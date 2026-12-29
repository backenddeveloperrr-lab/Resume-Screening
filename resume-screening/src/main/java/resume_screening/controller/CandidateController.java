
package resume_screening.controller;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.*;
import resume_screening.dto.TopCandidateDto;
import resume_screening.dto.CandidateDetailsDto;
import resume_screening.dto.CandidateListDto;
import resume_screening.entity.Candidate;
import resume_screening.service.CandidateService;

@RestController
@RequestMapping("/candidates")
@CrossOrigin(origins = "*")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    // Get all candidates for dashboard
    @GetMapping
    public List<CandidateListDto> getAllCandidates() {
        return candidateService.getAllCandidatesForList();
    }

    // Get candidate by ID
    @GetMapping("/{id}")
    public Optional<Candidate> getCandidateById(@PathVariable Long id) {
        return candidateService.getCandidateById(id);
    }

    // Get complete candidate details
    @GetMapping("/{id}/details")
    public Optional<CandidateDetailsDto> getCandidateDetails(
            @PathVariable Long id) {
        return candidateService.getCandidateDetails(id);
    }

    // Save candidate
    @PostMapping
    public Candidate saveCandidate(@RequestBody Candidate candidate) {
        return candidateService.saveCandidate(candidate);
    }

@GetMapping("/filter")

public List<CandidateListDto> filterCandidates(
       @RequestParam BigDecimal min,
        @RequestParam BigDecimal max) {

    if (min.compareTo(BigDecimal.ZERO) < 0
            || max.compareTo(new BigDecimal("100")) > 0
            || min.compareTo(max) > 0) {

        throw new IllegalArgumentException(
                "Match Score range must be between 0 and 100, with minimum not greater than maximum."
        );
    }

    return candidateService.getCandidatesByMatchScoreRange(min, max);
}

@GetMapping("/filter/location")
public List<CandidateListDto> filterCandidatesByLocation(
        @RequestParam String location) {

    if (location == null || location.isBlank()) {
        throw new IllegalArgumentException("Location is required");
    }

    return candidateService.getCandidatesByLocation(location);
}


@GetMapping("/top")
public List<TopCandidateDto> getOverallTopCandidates(
        @RequestParam(defaultValue = "10") int limit) {

    if (limit < 1 || limit > 100) {
        throw new IllegalArgumentException(
                "Limit must be between 1 and 100"
        );
    }

    return candidateService.getOverallTopCandidates(limit);
}

@GetMapping("/top/category")
public List<TopCandidateDto> getTopCandidatesByCategory(
        @RequestParam String category,
        @RequestParam(defaultValue = "5") int limit) {

    if (category == null || category.isBlank()) {
        throw new IllegalArgumentException("Category is required");
    }

    if (limit < 1 || limit > 100) {
        throw new IllegalArgumentException(
                "Limit must be between 1 and 100"
        );
    }

    return candidateService.getTopCandidatesByCategory(category, limit);
}


}
