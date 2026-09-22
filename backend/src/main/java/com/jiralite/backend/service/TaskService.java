package com.jiralite.backend.service;

import com.jiralite.backend.domain.Task;
import com.jiralite.backend.dto.TaskRequest;
import com.jiralite.backend.dto.TaskResponse;
import com.jiralite.backend.exception.ProjectNotFoundException;
import com.jiralite.backend.exception.TaskNotFoundException;
import com.jiralite.backend.mapper.TaskMapper;
import com.jiralite.backend.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

// Task 는 소유자를 따로 두지 않는다. 접근 가능 여부는 부모 Project 의 규칙(ProjectService)을 따른다.
@Service
@RequiredArgsConstructor
public class TaskService {
    private final TaskMapper taskMapper;
    private final ProjectService projectService;

    public List<TaskResponse> findAll(AuthUser user) {
        List<Task> tasks = user.isAdmin()
                ? taskMapper.findAll()
                : taskMapper.findAllByOwnerId(user.id());

        return tasks.stream()
                .map(TaskResponse::from)
                .toList();
    }

    public TaskResponse findById(Long id, AuthUser user) {
        return TaskResponse.from(findAccessibleOrThrow(id, user));
    }

    // 남의 Project 에 Task 를 만들 수 없다. 없는 Project 와 같은 404 PROJECT_NOT_FOUND.
    public void insert(TaskRequest taskRequest, AuthUser user) {
        projectService.findAccessibleOrThrow(taskRequest.getProjectId(), user);
        taskMapper.insert(taskRequest.toDomain());
    }

    // 현재 Task 에 접근할 수 있어야 하고(TASK_NOT_FOUND), 옮겨 갈 Project 에도 접근할 수 있어야 한다
    // (PROJECT_NOT_FOUND). 후자가 없으면 자기 Task 를 남의 Project 로 옮겨 넣을 수 있다.
    public void update(Long id, TaskRequest taskRequest, AuthUser user) {
        findAccessibleOrThrow(id, user);
        projectService.findAccessibleOrThrow(taskRequest.getProjectId(), user);

        Task task = taskRequest.toDomain();
        task.setId(id);
        taskMapper.update(task);
    }

    public void delete(Long id, AuthUser user) {
        findAccessibleOrThrow(id, user);
        taskMapper.delete(id);
    }

    // 없는 Task 와 남의 Project 에 속한 Task 를 같은 404 TASK_NOT_FOUND 로 응답한다.
    private Task findAccessibleOrThrow(Long id, AuthUser user) {
        Task task = taskMapper.findById(id);
        if (task == null) {
            throw new TaskNotFoundException(id);
        }
        try {
            projectService.findAccessibleOrThrow(task.getProjectId(), user);
        } catch (ProjectNotFoundException e) {
            throw new TaskNotFoundException(id);
        }
        return task;
    }
}
