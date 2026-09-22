package com.jiralite.backend.mapper;

import com.jiralite.backend.domain.Project;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProjectMapper {
    List<Project> findAll(@Param("limit") int limit, @Param("offset") long offset);

    long countAll();

    List<Project> findAllAccessibleBy(@Param("userId") Long userId,
                                      @Param("limit") int limit,
                                      @Param("offset") long offset);

    long countAccessibleBy(Long userId);

    Project findById(Long id);

    void insert(Project project);

    void update(Project project);

    void delete(Long id);
}
