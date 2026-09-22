package com.jiralite.backend.service;

import com.jiralite.backend.domain.User;
import com.jiralite.backend.domain.UserRole;
import com.jiralite.backend.dto.*;
import com.jiralite.backend.exception.InvalidCredentialsException;
import com.jiralite.backend.exception.LoginIdAlreadyExistsException;
import com.jiralite.backend.exception.UserNotFoundException;
import com.jiralite.backend.mapper.UserMapper;
import com.jiralite.backend.security.AuthUser;
import com.jiralite.backend.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;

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

    /**
     * 아이디 패스워드 검증
     * @param loginId
     * @param password
     * @return
     */
    private User validateCredentials(String loginId, String password) {
        User user = userMapper.findByLoginId(loginId);

        if(user == null) {
            throw new InvalidCredentialsException(loginId);
        }

        if(!passwordEncoder.matches(password, user.getPassword())) {
            throw new InvalidCredentialsException(loginId);
        }

        return user;
    }

    // id로 사용자 인증
    public AuthUser findAuthUser(Long id) {

        User user = userMapper.findById(id);

        if (user == null) {
            return null;
        }

        return new AuthUser(
                user.getId(),
                user.getRole()
        );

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
    public TokenResult login(LoginRequest loginRequest) {
        String loginId = normalizeLoginId(loginRequest.getLoginId());
        User user = validateCredentials(loginId, loginRequest.getPassword());

        String accessToken  = jwtTokenProvider.createAccessToken(user.getId());
        String refreshToken = refreshTokenService.issue(user.getId());

        return new TokenResult(accessToken, refreshToken);
    }

    /**
     * 전체 사용자 조회
     * @return
     */
    public List<UserResponse> findAll() {
        return userMapper.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }

    /**
     * 인증된 사용자 자신의 정보. Access Token 에는 id 만 있고 role 은 매 요청 DB 에서 읽으므로,
     * 화면이 아이디 / 이름 / role 을 알려면 이 조회가 필요하다.
     * JWT 필터가 이미 사용자 존재를 확인했지만, 그 사이 삭제된 경우를 위해 null 을 검사한다.
     */
    public UserResponse findMe(Long id) {
        User user = userMapper.findProfileById(id);
        if (user == null) {
            throw new UserNotFoundException("id=" + id);
        }
        return UserResponse.from(user);
    }

    public TokenResult reissue(String rawToken) {
        RotateResult result = refreshTokenService.rotate(rawToken);
        String accessToken = jwtTokenProvider.createAccessToken(result.userId());

        return new TokenResult(accessToken, result.rawToken());
    }

    public void logout(String rawToken) {
        refreshTokenService.revoke(rawToken);
    }


}
