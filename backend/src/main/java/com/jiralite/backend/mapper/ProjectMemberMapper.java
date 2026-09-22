package com.jiralite.backend.mapper;

import com.jiralite.backend.domain.ProjectMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProjectMemberMapper {
    void insert(@Param("projectId") Long projectId, @Param("userId") Long userId);

    int delete(@Param("projectId") Long projectId, @Param("userId") Long userId);

    boolean existsMember(@Param("projectId") Long projectId, @Param("userId") Long userId);

    // 소유자 또는 멤버인가 (담당자 자격 검사)
    boolean isParticipant(@Param("projectId") Long projectId, @Param("userId") Long userId);

    // 소유자(OWNER) + 멤버(MEMBER)
    List<ProjectMember> findParticipants(Long projectId);
}
