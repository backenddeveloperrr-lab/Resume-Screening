
package resume_screening.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "resume_batch")
@Data
public class ResumeBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String batchName;

    private LocalDateTime uploadedAt;

    private Integer totalResumes = 0;

    private Integer successful = 0;

    private Integer failed = 0;

    private Integer needsReview = 0;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 32)
    private BatchStatus status;

    @OneToMany(mappedBy = "batch")
    private List<Resume> resumes = new ArrayList<>();

    public enum BatchStatus {
        UPLOADED,
        PROCESSING,
        COMPLETED,
        PARTIALLY_COMPLETED,
        NEEDS_REVIEW,
        FAILED
    }
}
