
package resume_screening.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "screening_result")
@Data
public class ScreeningResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = true)
    private Category category;

    @Column(name = "confidence_score")
    private BigDecimal matchScore;

    private LocalDateTime classifiedAt;

    @Enumerated(EnumType.STRING)
    private ClassificationStatus classificationStatus;

    public enum ClassificationStatus {
        COMPLETED,
        NEEDS_REVIEW,
        FAILED
    }
}
