
package resume_screening.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

}
