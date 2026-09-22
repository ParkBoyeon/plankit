package com.jiralite.backend.exception;

import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.ErrorResponse.ValidationError;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.jiralite.backend.dto.ErrorResponse;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

import static com.jiralite.backend.filter.RequestIdFilter.MDC_KEY;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ProjectNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleProjectNotFound(ProjectNotFoundException e) {

        ErrorResponse response = ErrorResponse.of(
                "PROJECT_NOT_FOUND",
                e.getMessage()
        );

        log.warn("Project not found: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(response));

    }

    @ExceptionHandler(TaskNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleTaskNotFound(TaskNotFoundException e) {

        ErrorResponse response = ErrorResponse.of(
                "TASK_NOT_FOUND",
                e.getMessage()
        );

        log.warn("Task not found: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(response));

    }

    @ExceptionHandler(ProjectForbiddenException.class)
    public ResponseEntity<ApiResponse<Void>> handleProjectForbidden(ProjectForbiddenException e) {
        ErrorResponse response = ErrorResponse.of(
                "PROJECT_FORBIDDEN",
                "프로젝트를 관리할 권한이 없습니다."
        );

        log.warn("Project forbidden: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(ProjectHasTasksException.class)
    public ResponseEntity<ApiResponse<Void>> handleProjectHasTasks(ProjectHasTasksException e) {
        ErrorResponse response = ErrorResponse.of(
                "PROJECT_HAS_TASKS",
                "Task가 남아 있는 프로젝트는 삭제할 수 없습니다. Task를 먼저 삭제해 주세요."
        );

        log.warn("Project delete rejected: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleUserNotFound(UserNotFoundException e) {
        ErrorResponse response = ErrorResponse.of(
                "USER_NOT_FOUND",
                "사용자를 찾을 수 없습니다."
        );

        log.warn("User not found: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(ProjectMemberAlreadyExistsException.class)
    public ResponseEntity<ApiResponse<Void>> handleMemberAlreadyExists(ProjectMemberAlreadyExistsException e) {
        ErrorResponse response = ErrorResponse.of(
                "MEMBER_ALREADY_EXISTS",
                "이미 프로젝트에 참여 중인 사용자입니다."
        );

        log.warn("Member already exists: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(InvalidAssigneeException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidAssignee(InvalidAssigneeException e) {
        ErrorResponse response = ErrorResponse.of(
                "INVALID_ASSIGNEE",
                "담당자는 프로젝트 참여자여야 합니다."
        );

        log.warn("Invalid assignee: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationFailed(MethodArgumentNotValidException e){

        // 바인딩 실패(예: ?status=FOO, ?dueFrom=abc)의 기본 메시지는 변환기 내부 문구와 클래스명을 담는다.
        // 그대로 내보내지 않고 고정 문구로 바꾼다.
        List<ValidationError> fields = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ValidationError(
                        fe.getField(),
                        fe.isBindingFailure() ? "허용되지 않는 값입니다." : fe.getDefaultMessage()))
                .toList();

        ErrorResponse response = ErrorResponse.of(
                "VALIDATION_FAILED",
                "입력값이 올바르지 않습니다.",
                fields
        );

        log.warn(
                "Validation failed: {}",
                fields.stream()
                        .map(f -> f.field() + ": " + f.message())
                        .toList()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequest(HttpMessageNotReadableException e) {

        ErrorResponse response = ErrorResponse.of(
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );

        log.warn("Invalid request body: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleInternalError(Exception e) {
        ErrorResponse response = ErrorResponse.internalError(
                "INTERNAL_ERROR",
                "서버 오류가 발생했습니다.",
                MDC.get(MDC_KEY)
        );

        log.error("Unhandled exception", e);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(response));
    }



    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResourceFound(NoResourceFoundException e) {

        ErrorResponse response = ErrorResponse.of(
                "NOT_FOUND",
                "요청한 경로를 찾을 수 없습니다."
        );

        log.warn("No resource found: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotAllowed (HttpRequestMethodNotSupportedException e) {

        ErrorResponse response = ErrorResponse.of(
                "METHOD_NOT_ALLOWED",
                "지원하지 않는 요청 메서드입니다."
        );

        log.warn("Method not supported: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(LoginIdAlreadyExistsException.class)
    public ResponseEntity<ApiResponse<Void>> handleLoginIdAlreadyExists (LoginIdAlreadyExistsException e) {
        ErrorResponse response = ErrorResponse.of(
                "LOGIN_ID_ALREADY_EXISTS",
                "이미 존재하는 아이디 입니다."
        );

        log.warn("Already Exists LoginId: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationCredentials (InvalidCredentialsException e) {
        ErrorResponse response = ErrorResponse.of(
                "INVALID_CREDENTIALS",
                "로그인 정보가 일치하지 않습니다."
        );

        log.warn("Login failed: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(response));
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationRefresh (InvalidRefreshTokenException e) {
        ErrorResponse response = ErrorResponse.of(
                "INVALID_REFRESH_TOKEN",
                "다시 로그인해 주세요."
        );

        log.warn("Refresh failed: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(response));
    }

}
