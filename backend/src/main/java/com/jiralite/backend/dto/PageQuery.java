package com.jiralite.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

/**
 * offset 기반 페이지 요청. ?page=0&size=20
 *
 * size 상한을 두지 않으면 size=100000 으로 사실상 전체를 한 번에 가져갈 수 있어 Pagination 의 의미가 없어진다.
 * page 상한은 OFFSET 이 커질수록 DB 가 앞의 행을 전부 읽고 버려야 하기 때문이다(offset 방식의 본질적 비용).
 */
@Getter
@Setter
public class PageQuery {
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    @Min(0)
    @Max(10_000)
    private int page = 0;

    @Min(1)
    @Max(MAX_SIZE)
    private int size = DEFAULT_SIZE;

    // int 곱셈은 넘칠 수 있어 long 으로 계산한다
    public long getOffset() {
        return (long) page * size;
    }
}
