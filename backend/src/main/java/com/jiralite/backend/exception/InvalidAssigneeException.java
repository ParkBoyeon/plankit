package com.jiralite.backend.exception;

// 담당자가 Task 가 속한 Project 의 참여자(소유자 / 멤버)가 아닌 경우.
public class InvalidAssigneeException extends RuntimeException {
    public InvalidAssigneeException(Long projectId, Long assigneeId) {
        super("Assignee is not a participant: projectId=" + projectId + ", assigneeId=" + assigneeId);
    }
}
