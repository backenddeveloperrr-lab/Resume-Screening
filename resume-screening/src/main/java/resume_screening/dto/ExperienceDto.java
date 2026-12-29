
package resume_screening.dto;

import lombok.Data;

@Data
public class ExperienceDto {

    private String companyName;

    private String jobTitle;

    private String duration;

    private String description;

    private String experienceType;
}
