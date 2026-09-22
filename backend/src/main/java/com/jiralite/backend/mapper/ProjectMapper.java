package com.jiralite.backend.mapper;

import com.jiralite.backend.domain.Project;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ProjectMapper {
    List<Project> findAll();

    List<Project> findAllAccessibleBy(Long userId);

    Project findById(Long id);

    void insert(Project project);

    void update(Project project);

    void delete(Long id);
}
