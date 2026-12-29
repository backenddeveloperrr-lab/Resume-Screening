package resume_screening.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import resume_screening.entity.Category;
import resume_screening.repository.CategoryRepository;

class ResumeClassificationServiceTests {

    @Test
    void missingSkillsAreACompletedClassification() {
        ResumeClassificationService service =
                new ResumeClassificationService(mock(CategoryRepository.class));

        Map<String, Object> result = service.classifySkills(List.of());

        assertEquals("COMPLETED", result.get("classificationStatus"));
        assertNull(result.get("primaryCategory"));
        assertEquals(List.of(), result.get("matchedSkills"));
    }

    @Test
    void insufficientSkillEvidenceIsACompletedClassification() {
        ResumeClassificationService service =
                new ResumeClassificationService(mock(CategoryRepository.class));

        Map<String, Object> result = service.classifySkills(List.of("unmapped skill"));

        assertEquals("COMPLETED", result.get("classificationStatus"));
        assertNull(result.get("primaryCategory"));
    }

    @Test
    void createsTheMatchedCategoryWhenItHasNotBeenSeeded() {
        CategoryRepository repository = mock(CategoryRepository.class);
        when(repository.findByCategoryName("Java Development"))
                .thenReturn(Optional.empty());
        when(repository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResumeClassificationService service =
                new ResumeClassificationService(repository);
        Map<String, Object> result = service.classifySkills(
                List.of("java", "core java", "spring boot", "oop", "jdbc"));

        assertEquals("Java Development", result.get("primaryCategory"));
        verify(repository).save(any(Category.class));
    }
}

