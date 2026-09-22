package com.jiralite.backend.dto;

import com.jiralite.backend.domain.Project;
import com.jiralite.backend.domain.ProjectStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Builder
public class ProjectResponse {
    private Long id;
    private String name;
    private String description;
    private ProjectStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;
    // 멤버십이 생기면서 "내가 수정 / 삭제 / 멤버 관리를 할 수 있는가" 를 화면이 판단할 근거가 필요해졌다.
    private Long ownerId;

    public static ProjectResponse from (Project project) {
        return ProjectResponse.builder()
                .id(project.getId())
                .name(project.getName())
                .description(project.getDescription())
                .status(project.getStatus())
                .startDate(project.getStartDate())
                .endDate(project.getEndDate())
                .createdAt(project.getCreatedAt())
                .ownerId(project.getOwnerId())
                .build();
    }
}
