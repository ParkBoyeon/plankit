package com.jiralite.backend.mapper;

import com.jiralite.backend.domain.Task;
import com.jiralite.backend.domain.TaskStatus;
import com.jiralite.backend.dto.TaskSearchCondition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TaskMapper {
    /**
     * 조회자 정보(viewerId / admin)는 검색 조건과 분리된 파라미터다.
     * admin 이 false 면 viewerId 가 참여한 Project 의 Task 로 제한한다. 기본값(false)이 제한 쪽이다.
     */
    List<Task> search(@Param("c") TaskSearchCondition condition,
                      @Param("viewerId") Long viewerId,
                      @Param("admin") boolean admin,
                      @Param("limit") int limit,
                      @Param("offset") long offset);

    // search 와 같은 FROM + WHERE 조각을 쓴다
    long count(@Param("c") TaskSearchCondition condition,
               @Param("viewerId") Long viewerId,
               @Param("admin") boolean admin);

    Task findById(Long id);

    // Project 삭제 가능 여부 (소속 Task 가 있으면 FK 가 막는다)
    boolean existsByProjectId(Long projectId);

    void insert(Task task);

    void update(Task task);

    void updateStatus(@Param("id") Long id, @Param("status") TaskStatus status);

    void delete(Long id);

    // 멤버 제거 시, 그 Project 에서 그 사람이 맡은 Task 의 담당자를 해제한다
    int clearAssignee(@Param("projectId") Long projectId, @Param("userId") Long userId);
}
