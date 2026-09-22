package com.jiralite.backend.exception;

// 소속 Task 가 남아 있는 Project 삭제. tasks.project_id FK(ON DELETE 미지정)가 막는 상황을 409 로 알린다.
public class ProjectHasTasksException extends RuntimeException {
    public ProjectHasTasksException(Long projectId) {
        super("Project has tasks: projectId=" + projectId);
    }
}
