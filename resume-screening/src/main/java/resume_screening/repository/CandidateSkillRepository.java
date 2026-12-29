
package resume_screening.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.CandidateSkill;

public interface CandidateSkillRepository
        extends JpaRepository<CandidateSkill, Long> {

    boolean existsByCandidateIdAndSkillId(Long candidateId, Long skillId);

    List<CandidateSkill> findByCandidate_Id(Long candidateId);
}
