package com.jiralite.backend.dto;

import com.jiralite.backend.domain.TaskStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskStatusRequest {
    @NotNull
    private TaskStatus status;
}
