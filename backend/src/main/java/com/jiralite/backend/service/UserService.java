package com.jiralite.backend.service;

import com.jiralite.backend.domain.User;
import com.jiralite.backend.domain.UserRole;
import com.jiralite.backend.dto.UserRequest;
import com.jiralite.backend.dto.UserResponse;
import com.jiralite.backend.exception.EmailAlreadyExistsException;
import com.jiralite.backend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    private String normalizeEmail(String email) {
        return email.toLowerCase();
    }

    private void validateEmailNotDuplicated(String email) {

        if(userMapper.existsByEmail(email)){
            throw new EmailAlreadyExistsException(email);
        }

    }

    public UserResponse signup(UserRequest userRequest) {
        User user = userRequest.toDomain();

        // 정규화
        user.setEmail(normalizeEmail(user.getEmail()));

        // 중복검사
        validateEmailNotDuplicated(user.getEmail());

        // 비밀번호
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // role
        user.setRole(UserRole.USER);

        // insert
        userMapper.insert(user);

        return UserResponse.from(user);
    }


}
