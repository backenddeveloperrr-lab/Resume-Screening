package resume_screening.service;

import java.util.List;

import org.springframework.stereotype.Service;

import resume_screening.entity.Experience;
import resume_screening.repository.ExperienceRepository;

@Service
public class ExperienceService {

    private final ExperienceRepository experienceRepository;

    public ExperienceService(ExperienceRepository experienceRepository) {
        this.experienceRepository = experienceRepository;
    }

    public List<Experience> getAllExperience() {
        return experienceRepository.findAll();
    }

    public Experience saveExperience(Experience experience) {
        return experienceRepository.save(experience);
    }
}