package com.jiralite.backend.service;

import com.jiralite.backend.domain.Project;
import com.jiralite.backend.dto.PageQuery;
import com.jiralite.backend.dto.PageResponse;
import com.jiralite.backend.dto.ProjectRequest;
import com.jiralite.backend.dto.ProjectResponse;
import com.jiralite.backend.exception.ProjectForbiddenException;
import com.jiralite.backend.exception.ProjectNotFoundException;
import com.jiralite.backend.mapper.ProjectMapper;
import com.jiralite.backend.mapper.ProjectMemberMapper;
import com.jiralite.backend.security.AuthUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Project 접근 규칙의 단일 지점. Task / 멤버 관리도 여기의 두 메서드를 거친다.
 *
 *   읽기 (findReadableOrThrow)   ADMIN / 소유자 / 멤버      — 아니면 404
 *   관리 (findManageableOrThrow) ADMIN / 소유자             — 읽기 불가면 404, 읽기만 가능하면 403
 *
 * 읽을 수 없는 사용자에게는 없는 것과 같은 404 를 준다(존재를 알려주지 않는다).
 * 읽을 수 있는 멤버에게는 이미 존재를 아는 상태이므로 숨길 이유가 없어 403 을 준다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;

    // ADMIN 은 전체, 그 외는 소유하거나 멤버인 것만. 목록 필터링과 페이지 자르기는 SQL 에서 한다.
    public PageResponse<ProjectResponse> findAll(AuthUser user, PageQuery pageQuery) {
        int limit = pageQuery.getSize();
        long offset = pageQuery.getOffset();

        List<Project> projects;
        long total;
        if (user.isAdmin()) {
            projects = projectMapper.findAll(limit, offset);
            total = projectMapper.countAll();
        } else {
            projects = projectMapper.findAllAccessibleBy(user.id(), limit, offset);
            total = projectMapper.countAccessibleBy(user.id());
        }

        List<ProjectResponse> content = projects.stream()
                .map(ProjectResponse::from)
                .toList();
        return PageResponse.of(content, pageQuery, total);
    }

    public ProjectResponse findById(Long id, AuthUser user) {
        return ProjectResponse.from(findReadableOrThrow(id, user));
    }

    // 소유자는 요청 body 가 아니라 인증된 사용자에게서만 가져온다.
    public void insert(ProjectRequest projectRequest, AuthUser user) {
        Project project = projectRequest.toDomain();
        project.setOwnerId(user.id());
        projectMapper.insert(project);
    }

    public void update(Long id, ProjectRequest projectRequest, AuthUser user) {
        findManageableOrThrow(id, user);

        Project project = projectRequest.toDomain();
        project.setId(id);
        projectMapper.update(project);
    }

    public void delete(Long id, AuthUser user) {
        findManageableOrThrow(id, user);

        projectMapper.delete(id);
    }

    public Project findReadableOrThrow(Long id, AuthUser user) {
        Project project = projectMapper.findById(id);
        if (project == null) {
            throw new ProjectNotFoundException(id);
        }
        if (user.isAdmin() || project.isOwnedBy(user.id())
                || projectMemberMapper.existsMember(id, user.id())) {
            return project;
        }
        log.info("project access denied: projectId={}, userId={}, ownerId={}",
                id, user.id(), project.getOwnerId());
        throw new ProjectNotFoundException(id);
    }

    public Project findManageableOrThrow(Long id, AuthUser user) {
        Project project = findReadableOrThrow(id, user);
        if (user.isAdmin() || project.isOwnedBy(user.id())) {
            return project;
        }
        throw new ProjectForbiddenException(id, user.id());
    }
}
