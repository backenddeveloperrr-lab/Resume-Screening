
package resume_screening.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Data;

@Data
public class CandidateListDto {

    private Long id;

    private String name;

    private String email;

    private String location;

    private String category;

    private BigDecimal matchScore;

    private Double overallScore;

    private String classificationStatus;

    private List<String> skills;
}
