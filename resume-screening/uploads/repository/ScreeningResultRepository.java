package resume_screening.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.ScreeningResult;

public interface ScreeningResultRepository extends JpaRepository<ScreeningResult, Long> {

}