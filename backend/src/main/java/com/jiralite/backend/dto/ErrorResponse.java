package com.jiralite.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String code, String message, List<ValidationError> fields, String requestId) {

    public record ValidationError(String field, String message) {}

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, null, null);
    }

    // 검증 실패
    public static ErrorResponse of(String code, String message, List<ValidationError> fields) {
        return new ErrorResponse(code, message, fields, null);
    }

    // 서버 내부 오류 — 추적용 requestId 포함 정도
    public static ErrorResponse internalError(String code, String message, String requestId) {
        return new ErrorResponse(code, message, null, requestId);
    }

}