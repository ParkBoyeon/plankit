package com.jiralite.backend.service;

import com.jiralite.backend.domain.User;
import com.jiralite.backend.domain.UserRole;
import com.jiralite.backend.dto.LoginRequest;
import com.jiralite.backend.dto.SignupRequest;
import com.jiralite.backend.dto.SignupResponse;
import com.jiralite.backend.exception.InvalidCredentialsException;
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

    // 아이디 정규화
    private String normalizeLoginId(String loginId) {
        return loginId.toLowerCase();
    }

    // 이메일 정규화
    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()){
            return null;
        }
        return email.toLowerCase();
    }

    // 로그인 아이디 중복검사
    private void validateLoginIdNotDuplicated(String loginId) {
        if(userMapper.existsByLoginId(loginId)){
            throw new LoginIdAlreadyExistsException(loginId);
        }
    }

    // 아이디 패스워드 검증
    private void validateCredentials(String loginId, String password) {
        User user = userMapper.findByLoginId(loginId);

        if(user == null) {
            throw new InvalidCredentialsException(loginId);
        }

        if(!passwordEncoder.matches(password, user.getPassword())) {
            throw new InvalidCredentialsException(loginId);
        }

    }


    /**
     * 회원가입
     * @param signupRequest
     * @return
     */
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

    /**
     * 로그인
     * @param loginRequest
     * @return
     */
    public void login(LoginRequest loginRequest) {
        String loginId = normalizeLoginId(loginRequest.getLoginId());
        validateCredentials(loginId, loginRequest.getPassword());
    }


}
