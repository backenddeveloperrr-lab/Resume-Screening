
package resume_screening.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Data;

@Data
public class TopCandidateDto {

    private Long id;

    private String name;

    private String email;

    private String category;

    private BigDecimal matchScore;

    private Double overallScore;

    private List<String> skills;
}
