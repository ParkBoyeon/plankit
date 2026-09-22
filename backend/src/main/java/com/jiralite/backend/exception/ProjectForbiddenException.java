package com.jiralite.backend.exception;

// 조회는 가능하지만(멤버) 관리 권한(소유자 / ADMIN)이 없는 경우.
// 존재를 이미 아는 사용자이므로 404 로 숨길 이유가 없다 → 403.
public class ProjectForbiddenException extends RuntimeException {
    public ProjectForbiddenException(Long projectId, Long userId) {
        super("Project manage denied: projectId=" + projectId + ", userId=" + userId);
    }
}
