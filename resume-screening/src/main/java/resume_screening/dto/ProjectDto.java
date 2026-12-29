
package resume_screening.dto;

import java.util.List;
import lombok.Data;

@Data
public class ProjectDto {

    private String projectName;

    private List<String> technologies;

    private String description;

    private String role;
}
