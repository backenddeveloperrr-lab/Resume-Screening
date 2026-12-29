
package resume_screening.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import resume_screening.entity.ScreeningResult;

public interface ScreeningResultRepository
        extends JpaRepository<ScreeningResult, Long> {

    @Transactional
    void deleteByCandidate_Id(Long candidateId);

    Optional<ScreeningResult> findTopByCandidate_IdOrderByClassifiedAtDesc(
            Long candidateId
    );
}
