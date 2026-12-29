
package resume_screening.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import resume_screening.entity.Category;
import resume_screening.repository.CategoryRepository;

@Service
public class ResumeClassificationService {

    private final CategoryRepository categoryRepository;

    public ResumeClassificationService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    private static final Map<String, Integer> MAX_SCORES = Map.of(
            "Data Science", 8,
            "Data Analytics", 7,
            "MERN Stack Developer", 4,
            "Java Full Stack Developer", 3,
            "Python Full Stack Developer", 4,
            "Azure Cloud Developer", 1,
            "AWS Cloud Developer", 1
    );

    private static final String[] CATEGORIES = {
            "Data Science", "Data Analytics", "MERN Stack Developer",
            "Java Full Stack Developer", "Python Full Stack Developer",
            "Azure Cloud Developer", "AWS Cloud Developer"
    };

    public Map<String, Object> classifySkills(List<String> skills) {
        Map<String, Object> result = new LinkedHashMap<>();
        Set<String> values = new HashSet<>();
        if (skills != null) {
            for (String skill : skills) {
                if (skill != null && !skill.isBlank()) {
                    values.add(skill.trim().toLowerCase(Locale.ROOT));
                }
            }
        }

        Map<String, Integer> scores = new HashMap<>();
        Map<String, List<String>> matched = new HashMap<>();
        for (String category : CATEGORIES) {
            scores.put(category, 0);
            matched.put(category, new ArrayList<>());
        }

        addScore(values, scores, matched, "Data Science", 3,
                "machine learning", "deep learning", "scikit-learn", "tensorflow", "pytorch");
        addScore(values, scores, matched, "Data Science", 1,
                "python", "pandas", "numpy", "natural language processing");

        addScore(values, scores, matched, "Data Analytics", 2,
                "sql", "mysql", "postgresql", "excel", "power bi", "tableau", "data analysis", "data visualization");

        addScore(values, scores, matched, "MERN Stack Developer", 1,
                "mongodb", "express", "react", "node.js");

        addScore(values, scores, matched, "Java Full Stack Developer", 1,
                "java", "spring boot", "hibernate", "jpa");

        addScore(values, scores, matched, "Python Full Stack Developer", 1,
                "python", "django", "fastapi", "flask", "react", "angular", "vue", "html", "css", "javascript");

        addScore(values, scores, matched, "Azure Cloud Developer", 1,
                "azure", "azure devops", "azure functions", "azure app service", "azure virtual machines");
        addScore(values, scores, matched, "AWS Cloud Developer", 1,
                "aws", "ec2", "s3", "lambda", "iam", "vpc", "rds", "eks", "cloudformation");

        // Require coherent evidence for analytics and data-science categories.
        if (!(values.contains("python") && (values.contains("machine learning")
                || values.contains("deep learning") || values.contains("scikit-learn")
                || values.contains("tensorflow") || values.contains("pytorch")))) {
            scores.put("Data Science", 0);
            matched.get("Data Science").clear();
        }
        if (!((values.contains("sql") || values.contains("mysql") || values.contains("postgresql"))
                && (values.contains("excel") || values.contains("power bi") || values.contains("tableau")
                || values.contains("data analysis") || values.contains("data visualization")))) {
            scores.put("Data Analytics", 0);
            matched.get("Data Analytics").clear();
        }

        // Require complete stacks for full-stack categories; isolated keywords are insufficient.
        if (!(values.contains("mongodb") && values.contains("express")
                && values.contains("react") && values.contains("node.js"))) {
            scores.put("MERN Stack Developer", 0);
            matched.get("MERN Stack Developer").clear();
        }
        if (!(values.contains("java") && (values.contains("spring boot")
                || values.contains("hibernate") || values.contains("jpa")))) {
            scores.put("Java Full Stack Developer", 0);
            matched.get("Java Full Stack Developer").clear();
        }
        if (!(values.contains("python") && (values.contains("django") || values.contains("fastapi") || values.contains("flask"))
                && (values.contains("react") || values.contains("angular") || values.contains("vue")
                || values.contains("html") || values.contains("css") || values.contains("javascript")))) {
            scores.put("Python Full Stack Developer", 0);
            matched.get("Python Full Stack Developer").clear();
        }

        String best = null;
        int high = 0;
        int second = 0;
        for (String category : CATEGORIES) {
            int score = scores.get(category);
            if (score > high) {
                second = high;
                high = score;
                best = category;
            } else if (score > second) {
                second = score;
            }
        }

        boolean directCloudEvidence = "Azure Cloud Developer".equals(best)
                || "AWS Cloud Developer".equals(best);
        if (best == null || (high < 2 && !directCloudEvidence) || high == second) {
            result.put("primaryCategory", null);
            result.put("matchScore", null);
            result.put("classificationStatus", "NEEDS_REVIEW");
            result.put("matchedSkills", List.of());
            return result;
        }

        final String selectedDomain = best;
        final int selectedScore = high;
        Category category = categoryRepository.findByCategoryName(selectedDomain).orElseGet(() -> {
            Category created = new Category();
            created.setCategoryName(selectedDomain);
            created.setDescription("Approved resume screening domain");
            return categoryRepository.save(created);
        });
        BigDecimal matchScore = BigDecimal.valueOf(selectedScore)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(MAX_SCORES.get(selectedDomain)), 2, RoundingMode.HALF_UP)
                .min(BigDecimal.valueOf(100));
        result.put("primaryCategory", category.getCategoryName());
        result.put("matchScore", matchScore);
        result.put("classificationStatus", "COMPLETED");
        result.put("matchedSkills", matched.get(selectedDomain));
        return result;
    }

    private void addScore(
            Set<String> skillSet,
            Map<String, Integer> scores,
            Map<String, List<String>> matched,
            String category,
            int points,
            String... keywords) {

        for (String keyword : keywords) {
            if (skillSet.contains(keyword.toLowerCase(Locale.ROOT))) {
                scores.put(category, scores.get(category) + points);

                if (!matched.get(category).contains(keyword)) {
                    matched.get(category).add(keyword);
                }
            }
        }
    }

    private boolean hasAny(Set<String> skills, String... keywords) {
        for (String keyword : keywords) {
            if (skills.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
