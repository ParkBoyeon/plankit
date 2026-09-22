package com.jiralite.backend.service;

import com.jiralite.backend.domain.Project;
import com.jiralite.backend.domain.User;
import com.jiralite.backend.dto.ProjectMemberResponse;
import com.jiralite.backend.exception.ProjectMemberAlreadyExistsException;
import com.jiralite.backend.exception.UserNotFoundException;
import com.jiralite.backend.mapper.ProjectMemberMapper;
import com.jiralite.backend.mapper.TaskMapper;
import com.jiralite.backend.mapper.UserMapper;
import com.jiralite.backend.security.AuthUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 멤버 목록은 읽기 권한, 추가 / 제거는 관리 권한(소유자 / ADMIN). 판단은 ProjectService 에 위임한다.
@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberService {
    private final ProjectService projectService;
    private final ProjectMemberMapper projectMemberMapper;
    private final UserMapper userMapper;
    private final TaskMapper taskMapper;

    // 소유자 + 멤버. 담당자로 지정할 수 있는 사람의 목록이기도 하다.
    public List<ProjectMemberResponse> findParticipants(Long projectId, AuthUser user) {
        projectService.findReadableOrThrow(projectId, user);

        return projectMemberMapper.findParticipants(projectId).stream()
                .map(ProjectMemberResponse::from)
                .toList();
    }

    public void add(Long projectId, String loginId, AuthUser user) {
        Project project = projectService.findManageableOrThrow(projectId, user);

        // 회원가입(UserService.normalizeLoginId)과 같은 정규화 — 소문자
        User target = userMapper.findByLoginId(loginId.toLowerCase());
        if (target == null) {
            throw new UserNotFoundException(loginId);
        }
        // 소유자는 암묵적 참여자다. 멤버 행을 따로 만들지 않는다.
        if (project.isOwnedBy(target.getId()) || projectMemberMapper.existsMember(projectId, target.getId())) {
            throw new ProjectMemberAlreadyExistsException(projectId, target.getId());
        }
        try {
            projectMemberMapper.insert(projectId, target.getId());
        } catch (DuplicateKeyException e) {
            // 확인과 INSERT 사이에 같은 요청이 먼저 들어온 경우. PK 가 막아주고, 응답은 같은 409 로 맞춘다.
            throw new ProjectMemberAlreadyExistsException(projectId, target.getId());
        }
    }

    /**
     * 멤버 제거는 멱등하다 — 멤버가 아니면 아무 일도 없이 200.
     * 제거되면 그 사람이 이 Project 에서 맡던 Task 의 담당자를 같은 트랜잭션에서 해제한다.
     * 한쪽만 반영되면 "참여자가 아닌 담당자" 가 남는다.
     */
    @Transactional
    public void remove(Long projectId, Long userId, AuthUser user) {
        projectService.findManageableOrThrow(projectId, user);

        int removed = projectMemberMapper.delete(projectId, userId);
        if (removed == 0) {
            // 소유자 id 가 넘어와도 여기로 온다. 소유자의 담당은 해제하지 않는다.
            log.info("member remove: not a member, projectId={}, userId={}", projectId, userId);
            return;
        }
        int unassigned = taskMapper.clearAssignee(projectId, userId);
        log.info("member removed: projectId={}, userId={}, unassignedTasks={}", projectId, userId, unassigned);
    }
}
