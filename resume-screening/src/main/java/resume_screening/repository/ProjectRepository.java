
package resume_screening.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import resume_screening.entity.Project;

public interface ProjectRepository
        extends JpaRepository<Project, Long> {

    @Transactional
    void deleteByCandidate_Id(Long candidateId);
}
