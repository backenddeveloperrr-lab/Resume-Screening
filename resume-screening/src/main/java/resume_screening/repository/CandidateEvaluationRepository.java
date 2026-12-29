
package resume_screening.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.CandidateEvaluation;

public interface CandidateEvaluationRepository
        extends JpaRepository<CandidateEvaluation, Long> {

    Optional<CandidateEvaluation> findByResume_Id(Long resumeId);

    boolean existsByResume_Id(Long resumeId);
}
