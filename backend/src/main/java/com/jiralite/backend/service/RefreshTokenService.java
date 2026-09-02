package com.jiralite.backend.service;

import com.jiralite.backend.config.AuthProperties;
import com.jiralite.backend.domain.RefreshToken;
import com.jiralite.backend.mapper.RefreshTokenMapper;
import com.jiralite.backend.security.RefreshTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private final RefreshTokenMapper refreshTokenMapper;
    private final RefreshTokenProvider refreshTokenProvider;
    private final AuthProperties authProperties;

    public String issue(Long userId) {
        String rawToken = refreshTokenProvider.createToken();
        Long ttlSeconds = authProperties.refreshTokenExpiration().toSeconds();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setTokenHash(refreshTokenProvider.hash(rawToken));
        refreshToken.setFamilyId(UUID.randomUUID());

        refreshTokenMapper.insert(refreshToken, ttlSeconds);

        return rawToken;
    }
}
