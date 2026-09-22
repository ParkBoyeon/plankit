package com.jiralite.backend.service;

import com.jiralite.backend.domain.Task;
import com.jiralite.backend.domain.TaskStatus;
import com.jiralite.backend.dto.PageQuery;
import com.jiralite.backend.dto.PageResponse;
import com.jiralite.backend.dto.TaskRequest;
import com.jiralite.backend.dto.TaskResponse;
import com.jiralite.backend.dto.TaskSearchCondition;
import com.jiralite.backend.exception.InvalidAssigneeException;
import com.jiralite.backend.exception.ProjectNotFoundException;
import com.jiralite.backend.exception.TaskNotFoundException;
import com.jiralite.backend.mapper.ProjectMemberMapper;
import com.jiralite.backend.mapper.TaskMapper;
import com.jiralite.backend.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

// Task 는 소유자를 따로 두지 않는다. 접근 가능 여부는 부모 Project 의 읽기 규칙(ProjectService)을 따른다.
// 참여자(소유자 / 멤버)는 그 Project 의 Task 를 모두 만들고 고치고 지울 수 있다.
@Service
@RequiredArgsConstructor
public class TaskService {
    private final TaskMapper taskMapper;
    private final ProjectService projectService;
    private final ProjectMemberMapper projectMemberMapper;

    // 조회자 정보는 검색 조건 객체에 싣지 않고 별도 인자로 넘긴다 (TaskSearchCondition 주석 참조).
    public PageResponse<TaskResponse> search(TaskSearchCondition condition, PageQuery pageQuery, AuthUser user) {
        List<TaskResponse> content = taskMapper
                .search(condition, user.id(), user.isAdmin(), pageQuery.getSize(), pageQuery.getOffset())
                .stream()
                .map(TaskResponse::from)
                .toList();
        long total = taskMapper.count(condition, user.id(), user.isAdmin());

        return PageResponse.of(content, pageQuery, total);
    }

    public TaskResponse findById(Long id, AuthUser user) {
        return TaskResponse.from(findAccessibleOrThrow(id, user));
    }

    // 참여하지 않은 Project 에 Task 를 만들 수 없다. 없는 Project 와 같은 404 PROJECT_NOT_FOUND.
    public void insert(TaskRequest taskRequest, AuthUser user) {
        projectService.findReadableOrThrow(taskRequest.getProjectId(), user);
        validateAssignee(taskRequest.getProjectId(), taskRequest.getAssigneeId());

        taskMapper.insert(taskRequest.toDomain());
    }

    // 현재 Task 에 접근할 수 있어야 하고(TASK_NOT_FOUND), 옮겨 갈 Project 에도 참여해야 한다
    // (PROJECT_NOT_FOUND). 후자가 없으면 자기 Task 를 남의 Project 로 옮겨 넣을 수 있다.
    // 담당자는 "옮겨 간 뒤" 의 Project 기준으로 검사한다.
    public void update(Long id, TaskRequest taskRequest, AuthUser user) {
        findAccessibleOrThrow(id, user);
        projectService.findReadableOrThrow(taskRequest.getProjectId(), user);
        validateAssignee(taskRequest.getProjectId(), taskRequest.getAssigneeId());

        Task task = taskRequest.toDomain();
        task.setId(id);
        taskMapper.update(task);
    }

    // 상태만 바꾼다. 다른 필드를 함께 보내야 하는 PUT 과 달리 칸반의 상태 이동처럼 한 필드만 다룬다.
    public void updateStatus(Long id, TaskStatus status, AuthUser user) {
        findAccessibleOrThrow(id, user);
        taskMapper.updateStatus(id, status);
    }

    public void delete(Long id, AuthUser user) {
        findAccessibleOrThrow(id, user);
        taskMapper.delete(id);
    }

    // 없는 Task 와 참여하지 않은 Project 의 Task 를 같은 404 TASK_NOT_FOUND 로 응답한다.
    private Task findAccessibleOrThrow(Long id, AuthUser user) {
        Task task = taskMapper.findById(id);
        if (task == null) {
            throw new TaskNotFoundException(id);
        }
        try {
            projectService.findReadableOrThrow(task.getProjectId(), user);
        } catch (ProjectNotFoundException e) {
            throw new TaskNotFoundException(id);
        }
        return task;
    }

    // 담당자는 선택이다. 지정했다면 그 Project 의 참여자(소유자 / 멤버)여야 한다. ADMIN 도 예외가 아니다.
    private void validateAssignee(Long projectId, Long assigneeId) {
        if (assigneeId == null) {
            return;
        }
        if (!projectMemberMapper.isParticipant(projectId, assigneeId)) {
            throw new InvalidAssigneeException(projectId, assigneeId);
        }
    }
}
