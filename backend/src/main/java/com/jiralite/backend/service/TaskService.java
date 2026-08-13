package com.jiralite.backend.service;

import com.jiralite.backend.domain.Task;
import com.jiralite.backend.dto.TaskRequest;
import com.jiralite.backend.dto.TaskResponse;
import com.jiralite.backend.exception.ProjectNotFoundException;
import com.jiralite.backend.exception.TaskNotFoundException;
import com.jiralite.backend.mapper.ProjectMapper;
import com.jiralite.backend.mapper.TaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {
    private final TaskMapper taskMapper;
    private final ProjectMapper projectMapper;

    public List<TaskResponse> findAll(){
        return taskMapper.findAll().stream()
                .map(TaskResponse::from)
                .toList();
    }

    public TaskResponse findById(Long id){
        Task task = findByIdOrThrow(id);
        return TaskResponse.from(task);
    }

    public void insert(TaskRequest taskRequest) {
        validateProjectExists(taskRequest.getProjectId());
        taskMapper.insert(taskRequest.toDomain());
    }

    public void update(Long id, TaskRequest taskRequest) {
        findByIdOrThrow(id);
        validateProjectExists(taskRequest.getProjectId());
        Task task = taskRequest.toDomain();
        task.setId(id);
        taskMapper.update(task);
    }

    public void delete(Long id) {
        findByIdOrThrow(id);
        taskMapper.delete(id);
    }

    private Task findByIdOrThrow(Long id) {
        Task task = taskMapper.findById(id);
        if (task == null) {
            throw new TaskNotFoundException(id);
        }
        return task;
    }

    private void validateProjectExists(Long projectId) {
        if(!projectMapper.existsById(projectId)) {
            throw new ProjectNotFoundException(projectId);
        }
    }


}
