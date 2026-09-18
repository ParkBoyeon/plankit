package com.jiralite.backend.service;

import com.jiralite.backend.config.AuthProperties;
import com.jiralite.backend.domain.RefreshToken;
import com.jiralite.backend.exception.InvalidRefreshTokenException;
import com.jiralite.backend.mapper.RefreshTokenMapper;
import com.jiralite.backend.security.RefreshTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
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

    public RefreshToken findLiving(String rawToken) {

        if (rawToken == null) {
            throw new InvalidRefreshTokenException("cookie missing");
        }
        String tokenHash = refreshTokenProvider.hash(rawToken);

        log.info("refresh lookup: length={}, hashPrefix={}",
                rawToken.length(),
                tokenHash.substring(0, 16));

        RefreshToken refreshToken = refreshTokenMapper.findByTokenHash(tokenHash);

        if (refreshToken == null) {
            throw new InvalidRefreshTokenException("not found");
        } else if (refreshToken.getRevokedAt() != null) {
            throw new InvalidRefreshTokenException("revoked");
        } else if (refreshToken.getUsedAt() != null) {
            throw new InvalidRefreshTokenException("already used");
        } else if (refreshToken.isExpired()) {
            throw new InvalidRefreshTokenException("expired");
        }

        return refreshToken;
    }

    private void markUsed(Long id) {
        int result = refreshTokenMapper.markUsed(id);

        if (result == 0) {
            throw new InvalidRefreshTokenException("already used (race)");
        }

    }

    public void rotate(String rawToken) {
        RefreshToken refreshToken = findLiving(rawToken);
        markUsed(refreshToken.getId());
    }
}