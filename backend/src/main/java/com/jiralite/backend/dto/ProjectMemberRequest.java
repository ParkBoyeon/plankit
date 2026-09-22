package com.jiralite.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

// 멤버는 내부 id 가 아니라 로그인 아이디로 초대한다. 사용자는 서로의 내부 id 를 모른다.
@Getter
@Setter
public class ProjectMemberRequest {
    @NotBlank
    private String loginId;
}
