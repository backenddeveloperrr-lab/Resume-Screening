
package resume_screening.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import resume_screening.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByCategoryName(String categoryName);
}
