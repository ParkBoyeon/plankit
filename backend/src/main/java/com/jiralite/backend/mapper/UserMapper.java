package com.jiralite.backend.mapper;

import com.jiralite.backend.domain.User;
import org.apache.ibatis.annotations.Mapper;


@Mapper
public interface UserMapper {
    void insert(User user);

    boolean existsByLoginId(String loginId);
}
