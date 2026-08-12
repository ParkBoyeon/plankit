package com.jiralite.backend.controller;
import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.TaskRequest;
import com.jiralite.backend.dto.TaskResponse;
import com.jiralite.backend.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService taskService;

    @GetMapping
    public ApiResponse<List<TaskResponse>> findAll() {
        return ApiResponse.success(taskService.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<TaskResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(taskService.findById(id));
    }

    @PostMapping
    public ApiResponse<Void> insert(@RequestBody @Valid TaskRequest taskRequest) {
        taskService.insert(taskRequest);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestBody @Valid TaskRequest taskRequest) {
        taskService.update(id, taskRequest);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id){
        taskService.delete(id);
        return ApiResponse.success(null);
    }

}
