package resume_screening.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.Education;

public interface EducationRepository extends JpaRepository<Education, Long> {

}