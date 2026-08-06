package com.jiralite.backend.controller;

import com.jiralite.backend.domain.Project;
import com.jiralite.backend.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService projectService;

    @GetMapping
    public List<Project> findAll() {
        return projectService.findAll();
    }

    @GetMapping("/{id}")
    public Project findById(@PathVariable Long id) {
        return projectService.findById(id);
    }

    @PostMapping
    public void insert(@RequestBody Project project) {
        projectService.insert(project);
    }

    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody Project project) {
        project.setId(id);
        projectService.update(project);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        projectService.delete(id);
    }
}
