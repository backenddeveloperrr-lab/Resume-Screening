
package resume_screening.dto;

import lombok.Data;

@Data
public class EducationDto {

    private String degree;

    private String branch;

    private String college;

    private Integer graduationYear;

    private Double percentageOrCgpa;

    private String marksType;

    private String educationLevel;
}
