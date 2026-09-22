package com.jiralite.backend.dto;

import java.util.List;

/**
 * 목록 응답. data 가 배열이던 것을 이 객체로 감싼다.
 *
 * totalElements 는 목록과 같은 조건의 COUNT 쿼리 결과다. 두 쿼리는 별도 문장이라
 * 그 사이에 데이터가 바뀌면 드물게 어긋날 수 있다(READ COMMITTED). 화면 표시용 값으로 본다.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext
) {
    public static <T> PageResponse<T> of(List<T> content, PageQuery pageQuery, long totalElements) {
        int size = pageQuery.getSize();
        int totalPages = (int) ((totalElements + size - 1) / size);
        boolean hasNext = pageQuery.getOffset() + content.size() < totalElements;
        return new PageResponse<>(content, pageQuery.getPage(), size, totalElements, totalPages, hasNext);
    }
}
