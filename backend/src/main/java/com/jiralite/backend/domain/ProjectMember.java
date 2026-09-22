package com.jiralite.backend.domain;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

// 참여자 목록 조회 결과. users 와 JOIN 한 행이다.
@Getter
@Setter
public class ProjectMember {
    private Long userId;
    private String loginId;
    private String name;
    private ProjectMemberRole role;
    private LocalDateTime joinedAt;
}
