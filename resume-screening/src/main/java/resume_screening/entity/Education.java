
package resume_screening.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "education")
@Data
public class Education {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String degree;

    private String branch;

    private String college;

    private Integer graduationYear;

    private Double percentageOrCgpa;
    @Column(name = "marks_type")
    private String marksType;

    @Column(name = "education_level", length = 32)
    private String educationLevel;
    @ManyToOne
    @JoinColumn(name = "candidate_id")
    private Candidate candidate;
}
