package com.jiralite.backend.controller;
import com.jiralite.backend.dto.TaskRequest;
import com.jiralite.backend.dto.TaskResponse;
import com.jiralite.backend.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService taskService;

    @GetMapping
    public List<TaskResponse> findAll() {
        return taskService.findAll();
    }

    @GetMapping("/{id}")
    public TaskResponse findById(@PathVariable Long id) {
        return taskService.findById(id);
    }

    @PostMapping
    public void insert(@RequestBody TaskRequest taskRequest) {
        taskService.insert(taskRequest);
    }

    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody TaskRequest taskRequest) {
        taskService.update(id, taskRequest);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id){
        taskService.delete(id);
    }

}
