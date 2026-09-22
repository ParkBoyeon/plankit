package com.jiralite.backend.exception;

// 이미 멤버이거나 소유자 본인인 경우. 소유자는 암묵적 참여자라 멤버로 추가하지 않는다.
public class ProjectMemberAlreadyExistsException extends RuntimeException {
    public ProjectMemberAlreadyExistsException(Long projectId, Long userId) {
        super("Already a participant: projectId=" + projectId + ", userId=" + userId);
    }
}
