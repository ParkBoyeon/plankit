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

    // JWT 필터가 매 요청 호출한다 — ID, ROLE 만 조회
    User findById(Long id);

    // 내 정보 조회용 — 비밀번호를 제외한 프로필 컬럼
    User findProfileById(Long id);

    List<User> findAll();


}
