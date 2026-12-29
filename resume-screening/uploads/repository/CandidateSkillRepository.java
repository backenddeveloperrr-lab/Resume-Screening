package resume_screening.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.CandidateSkill;

public interface CandidateSkillRepository extends JpaRepository<CandidateSkill, Long> {

}