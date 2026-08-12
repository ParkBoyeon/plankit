package com.jiralite.backend.dto;

import com.jiralite.backend.domain.Project;
import com.jiralite.backend.domain.ProjectStatus;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ProjectRequest {
    @NotBlank @Size(max = 100)
    private String name;
    @Size(max = 500)
    private String description;
    @NotNull
    private ProjectStatus status;
    private LocalDate startDate;
    private LocalDate endDate;

    public Project toDomain() {
        Project project = new Project();
        project.setName(name);
        project.setDescription(description);
        project.setStatus(status);
        project.setStartDate(startDate);
        project.setEndDate(endDate);

        return project;
    }

    @AssertTrue(message = "종료일은 시작일보다 빠를 수 없습니다")
    public boolean isEndDateAfterStartDate() {
        if (startDate == null || endDate == null) {
            return true;
        }
        return !endDate.isBefore(startDate);
    }

}
