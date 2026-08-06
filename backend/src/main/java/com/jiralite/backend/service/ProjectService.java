package com.jiralite.backend.service;

import com.jiralite.backend.domain.Project;
import com.jiralite.backend.mapper.ProjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectMapper projectMapper;

    public List<Project> findAll() {
        return projectMapper.findAll();
    }

    public Project findById(Long id) {
        return projectMapper.findById(id);
    }

    public void insert(Project project) {
        projectMapper.insert(project);
    }

    public void update(Project project) {
        projectMapper.update(project);
    }

    public void delete(Long id) {
        projectMapper.delete(id);
    }
}
