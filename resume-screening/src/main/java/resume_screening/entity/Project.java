
    package resume_screening.entity;

    import jakarta.persistence.*;
    import lombok.Data;

    @Entity
    @Table(name = "project")
    @Data
    public class Project {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        private String projectName;

        @Column(length = 1000)
        private String technologies;

        @Column(length = 2000)
        private String description;

        private String role;

        @ManyToOne
        @JoinColumn(name = "candidate_id")
        private Candidate candidate;
    }
