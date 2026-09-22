package com.jiralite.backend.service;

import com.jiralite.backend.domain.Project;
import com.jiralite.backend.dto.ProjectRequest;
import com.jiralite.backend.dto.ProjectResponse;
import com.jiralite.backend.exception.ProjectNotFoundException;
import com.jiralite.backend.mapper.ProjectMapper;
import com.jiralite.backend.security.AuthUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectMapper projectMapper;

    // ADMIN 은 전체, USER 는 자기 소유만. 목록 필터링은 SQL 에서 한다.
    public List<ProjectResponse> findAll(AuthUser user) {
        List<Project> projects = user.isAdmin()
                ? projectMapper.findAll()
                : projectMapper.findAllByOwnerId(user.id());

        return projects.stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse findById(Long id, AuthUser user) {
        return ProjectResponse.from(findAccessibleOrThrow(id, user));
    }

    // 소유자는 요청 body 가 아니라 인증된 사용자에게서만 가져온다.
    public void insert(ProjectRequest projectRequest, AuthUser user) {
        Project project = projectRequest.toDomain();
        project.setOwnerId(user.id());
        projectMapper.insert(project);
    }

    public void update(Long id, ProjectRequest projectRequest, AuthUser user) {
        findAccessibleOrThrow(id, user);

        Project project = projectRequest.toDomain();
        project.setId(id);
        projectMapper.update(project);
    }

    public void delete(Long id, AuthUser user) {
        findAccessibleOrThrow(id, user);

        projectMapper.delete(id);
    }

    /**
     * Project 접근 규칙의 단일 지점. Task 접근도 이 메서드를 거친다.
     * 없는 Project 와 남의 Project 를 같은 404 로 응답한다 — 구분해 응답하면 남의 Project 가
     * 존재한다는 사실을 알려주게 된다. 구분은 서버 로그에만 남긴다.
     */
    public Project findAccessibleOrThrow(Long id, AuthUser user) {
        Project project = projectMapper.findById(id);
        if (project == null) {
            throw new ProjectNotFoundException(id);
        }
        if (!user.isAdmin() && !project.isOwnedBy(user.id())) {
            log.info("project access denied: projectId={}, userId={}, ownerId={}",
                    id, user.id(), project.getOwnerId());
            throw new ProjectNotFoundException(id);
        }
        return project;
    }
}
