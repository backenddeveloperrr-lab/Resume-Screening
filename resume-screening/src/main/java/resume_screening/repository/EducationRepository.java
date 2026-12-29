
package resume_screening.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import resume_screening.entity.Education;

public interface EducationRepository
        extends JpaRepository<Education, Long> {

    List<Education> findByCandidate_Id(Long candidateId);

    @Transactional
    void deleteByCandidate_Id(Long candidateId);
}
