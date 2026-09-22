package com.jiralite.backend.dto;

import com.jiralite.backend.domain.ProjectMember;
import com.jiralite.backend.domain.ProjectMemberRole;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ProjectMemberResponse {
    private Long userId;
    private String loginId;
    private String name;
    private ProjectMemberRole role;
    private LocalDateTime joinedAt;

    public static ProjectMemberResponse from(ProjectMember member) {
        return ProjectMemberResponse.builder()
                .userId(member.getUserId())
                .loginId(member.getLoginId())
                .name(member.getName())
                .role(member.getRole())
                .joinedAt(member.getJoinedAt())
                .build();
    }
}
