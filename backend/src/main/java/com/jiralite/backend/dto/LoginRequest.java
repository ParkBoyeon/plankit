package com.jiralite.backend.dto;

import com.jiralite.backend.domain.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {
    @NotBlank
    @Schema(example = "boyeon01")
    private String loginId;
    @NotBlank
    @Schema(example = "password123")
    private String password;


}
