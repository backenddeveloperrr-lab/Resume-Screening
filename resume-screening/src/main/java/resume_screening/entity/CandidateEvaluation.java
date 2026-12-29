
package resume_screening.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "candidate_evaluation")
@Data
public class CandidateEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id", nullable = false, unique = true)
    private Resume resume;

    private Double overallScore;

    private String evaluationConfidence;

    private Double evidenceCoverage;

    private String primaryDomain;

    private String secondaryDomain;

    @Column(columnDefinition = "LONGTEXT")
    private String evaluationDetails;

    private LocalDateTime evaluatedAt;
}
