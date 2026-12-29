	
	package resume_screening.repository;
	
	import java.util.List;
	import java.util.Optional;
	
	import org.springframework.data.jpa.repository.JpaRepository;
	
	import resume_screening.entity.Resume;
	
	public interface ResumeRepository
	        extends JpaRepository<Resume, Long> {
	
	    Optional<Resume> findFirstByCandidate_IdOrderByUploadedAtDesc(
	            Long candidateId
	    );
	
	    List<Resume> findByBatch_IdOrderByUploadedAtAsc(Long batchId);
	}
