package com.jiralite.backend.mapper;

import com.jiralite.backend.domain.Task;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface TaskMapper {
    List<Task> findAll();

    List<Task> findAllByOwnerId(Long ownerId);

    Task findById(Long id);

    void insert(Task task);

    void update(Task task);

    void delete(Long id);
}
