
package resume_screening.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(
    name = "candidate_skill",
    uniqueConstraints = {
        @UniqueConstraint(
            columnNames = {"candidate_id", "skill_id"}
        )
    }
)
@Data
public class CandidateSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;
}
