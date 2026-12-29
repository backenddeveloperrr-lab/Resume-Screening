
package resume_screening.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import resume_screening.entity.ResumeBatch;

public interface ResumeBatchRepository
        extends JpaRepository<ResumeBatch, Long> {
}
