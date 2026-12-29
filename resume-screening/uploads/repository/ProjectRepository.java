package resume_screening.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {

}