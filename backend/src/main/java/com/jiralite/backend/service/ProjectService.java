package com.jiralite.backend.service;

import com.jiralite.backend.domain.Project;
import com.jiralite.backend.dto.ProjectRequest;
import com.jiralite.backend.dto.ProjectResponse;
import com.jiralite.backend.exception.ProjectNotFoundException;
import com.jiralite.backend.mapper.ProjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectMapper projectMapper;

    public List<ProjectResponse> findAll() {
        return projectMapper.findAll().stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse findById(Long id) {
        Project project = findByIdOrThrow(id);
        return ProjectResponse.from(project);
    }

    public void insert(ProjectRequest projectRequest) {
        projectMapper.insert(projectRequest.toDomain());
    }

    public void update(Long id, ProjectRequest projectRequest) {
        findByIdOrThrow(id);

        Project project = projectRequest.toDomain();
        project.setId(id);
        projectMapper.update(project);
    }

    public void delete(Long id) {
        findByIdOrThrow(id);

        projectMapper.delete(id);
    }

    // 예외처리 헬퍼 - id 없는 경우
    private Project findByIdOrThrow(Long id) {
        Project project = projectMapper.findById(id);
        if (project == null) {
            throw new ProjectNotFoundException(id);
        }
        return project;
    }
}
