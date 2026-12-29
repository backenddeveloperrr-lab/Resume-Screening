
package resume_screening.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "experience")
@Data
public class Experience {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String companyName;

    private String jobTitle;

    private String duration;

    @Column(length = 2000)
    private String description;

    private String experienceType;

    @ManyToOne
    @JoinColumn(name = "candidate_id")
    private Candidate candidate;
}
