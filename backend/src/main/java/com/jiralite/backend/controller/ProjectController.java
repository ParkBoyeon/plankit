package com.jiralite.backend.controller;

import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.ProjectRequest;
import com.jiralite.backend.dto.ProjectResponse;
import com.jiralite.backend.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService projectService;

    @GetMapping
    public ApiResponse<List<ProjectResponse>> findAll() {
        return ApiResponse.success(projectService.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<ProjectResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(projectService.findById(id));
    }

    @PostMapping
    public ApiResponse<Void> insert(@RequestBody @Valid ProjectRequest projectRequest) {
        projectService.insert(projectRequest);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestBody @Valid ProjectRequest projectRequest) {
        projectService.update(id, projectRequest);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        projectService.delete(id);
        return ApiResponse.success(null);
    }
}
