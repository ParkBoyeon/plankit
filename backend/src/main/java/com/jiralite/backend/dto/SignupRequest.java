package com.jiralite.backend.dto;

import com.jiralite.backend.domain.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SignupRequest {
    @NotBlank
    @Size(min = 4, max = 30)
    @Pattern(
            regexp = "^[a-z0-9]+$",
            message = "아이디는 영문 소문자와 숫자를 사용하여 4~30자로 입력해주세요."
    )
    @Schema(description = "로그인 아이디. 영문 소문자와 숫자만", example = "boyeon01")
    private String loginId;
    @Size(max = 100)
    @Email
    @Pattern(
            regexp = "^[^A-Z]*$",
            message = "이메일은 영문 소문자로 입력해주세요."
    )
    @Schema(description = "선택 항목. 비워두면 null로 저장된다", example = "boyeon@example.com")
    private String email;
    @NotBlank @Size(min = 8, max = 72)
    @Schema(example = "password123")
    private String password;
    @NotBlank @Size(max = 100)
    @Schema(example = "박보연")
    private String name;



    public User toDomain() {
        User user = new User();
        user.setEmail(email);
        user.setPassword(password);
        user.setName(name);
        user.setLoginId(loginId);
        return user;
    }
}
