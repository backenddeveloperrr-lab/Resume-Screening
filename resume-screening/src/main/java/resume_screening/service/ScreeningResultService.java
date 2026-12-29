package resume_screening.service;

import java.util.List;

import org.springframework.stereotype.Service;

import resume_screening.entity.ScreeningResult;
import resume_screening.repository.ScreeningResultRepository;

@Service
public class ScreeningResultService {

    private final ScreeningResultRepository screeningResultRepository;

    public ScreeningResultService(ScreeningResultRepository screeningResultRepository) {
        this.screeningResultRepository = screeningResultRepository;
    }

    public List<ScreeningResult> getAllResults() {
        return screeningResultRepository.findAll();
    }

    public ScreeningResult saveResult(ScreeningResult result) {
        return screeningResultRepository.save(result);
    }
}