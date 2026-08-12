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

    public Task toDomain() {
        Task task = new Task();
        task.setProjectId(projectId);
        task.setTitle(title);
        task.setDescription(description);
        task.setStatus(status);
        task.setPriority(priority);
        task.setDueDate(dueDate);

        return task;
    }
}
