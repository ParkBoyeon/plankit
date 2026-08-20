package com.jiralite.backend.service;

import com.jiralite.backend.domain.User;
import com.jiralite.backend.domain.UserRole;
import com.jiralite.backend.dto.SignupRequest;
import com.jiralite.backend.dto.SignupResponse;
import com.jiralite.backend.exception.LoginIdAlreadyExistsException;
import com.jiralite.backend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    private String normalizeLoginId(String loginId) {
        return loginId.toLowerCase();
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()){
            return null;
        }
        return email.toLowerCase();
    }

    private void validateLoginIdNotDuplicated(String loginId) {

        if(userMapper.existsByLoginId(loginId)){
            throw new LoginIdAlreadyExistsException(loginId);
        }

    }

    public SignupResponse signup(SignupRequest signupRequest) {
        User user = signupRequest.toDomain();

        user.setLoginId(normalizeLoginId(user.getLoginId()));
        user.setEmail(normalizeEmail(user.getEmail()));

        // 중복검사
        validateLoginIdNotDuplicated(user.getLoginId());

        // 비밀번호
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // role
        user.setRole(UserRole.USER);

        // insert
        userMapper.insert(user);

        return SignupResponse.from(user);
    }


}
