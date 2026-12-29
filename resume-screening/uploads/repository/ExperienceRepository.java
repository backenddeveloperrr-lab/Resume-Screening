package resume_screening.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.Experience;

public interface ExperienceRepository extends JpaRepository<Experience, Long> {

}