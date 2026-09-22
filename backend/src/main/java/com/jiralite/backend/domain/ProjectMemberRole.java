package com.jiralite.backend.domain;

// 참여자 목록에서 소유자와 멤버를 구분한다. DB 에 저장하지 않는다 (소유자는 projects.owner_id).
public enum ProjectMemberRole {
    OWNER, MEMBER
}
