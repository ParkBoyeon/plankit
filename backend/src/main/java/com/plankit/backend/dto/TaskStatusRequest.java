package com.plankit.backend.dto;

import com.plankit.backend.domain.TaskStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskStatusRequest {
    @NotNull
    private TaskStatus status;
}
