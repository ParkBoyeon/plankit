package com.jiralite.backend.dto;

import com.jiralite.backend.domain.Priority;
import com.jiralite.backend.domain.Task;
import com.jiralite.backend.domain.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class TaskRequest {
    @NotNull
    private Long projectId;
    @Size(max = 200)
    @NotBlank
    private String title;
    @Size(max = 1000)
    private String description;
    @NotNull
    private TaskStatus status;
    @NotNull
    private Priority priority;
    private LocalDate dueDate;
    // 선택. PUT 이므로 null 을 보내면 담당자가 해제된다. 대상 Project 의 참여자만 가능하다.
    private Long assigneeId;

    public Task toDomain() {
        Task task = new Task();
        task.setProjectId(projectId);
        task.setTitle(title);
        task.setDescription(description);
        task.setStatus(status);
        task.setPriority(priority);
        task.setDueDate(dueDate);
        task.setAssigneeId(assigneeId);

        return task;
    }
}
