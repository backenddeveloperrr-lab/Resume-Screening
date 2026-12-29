
package resume_screening.dto;

import java.util.List;
import lombok.Data;

@Data
public class ResumeExtractionDto {

    private String name;
    private String email;
    private String phone;
    private String location;

    private List<String> skills;

    private List<EducationDto> education;

    private List<ExperienceDto> experience;

    private List<ProjectDto> projects;

    // Newly added fields
    private List<String> certifications;

    private List<String> achievements;
}
