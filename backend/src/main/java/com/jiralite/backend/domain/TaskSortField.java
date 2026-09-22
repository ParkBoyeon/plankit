package com.jiralite.backend.domain;

// 정렬 가능한 컬럼의 화이트리스트. 이 enum 밖의 값은 바인딩 단계에서 400 이 된다.
// SQL 에는 문자열로 들어가지 않고 TaskMapper.xml 의 <choose> 가 컬럼으로 바꾼다 (${} 를 쓰지 않는다).
public enum TaskSortField {
    CREATED_AT, UPDATED_AT, PRIORITY, DUE_DATE
}
