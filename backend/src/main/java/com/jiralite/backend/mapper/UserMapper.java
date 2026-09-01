package com.jiralite.backend.mapper;

import com.jiralite.backend.domain.User;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;


@Mapper
public interface UserMapper {
    void insert(User user);

    /**
     * 아이디 존재여부 확인
     * @param loginId
     * @return
     */
    boolean existsByLoginId(String loginId);

    User findByLoginId(String loginId);

    User findById(Long id);

    List<User> findAll();


}
