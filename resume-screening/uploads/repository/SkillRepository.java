package resume_screening.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.Skill;

public interface SkillRepository extends JpaRepository<Skill, Long> {

}