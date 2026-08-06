package com.jiralite.backend.service;

import com.jiralite.backend.domain.Task;
import com.jiralite.backend.mapper.TaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {
    private final TaskMapper taskMapper;

    public List<Task> findAll(){
        return taskMapper.findAll();
    }

    public Task findById(Long id){
        return taskMapper.findById(id);
    }

    public void insert(Task task) {
        taskMapper.insert(task);
    }

    public void update(Task task) {
        taskMapper.update(task);
    }

    public void delete(Long id) {
        taskMapper.delete(id);
    }
}
