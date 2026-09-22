package com.jiralite.backend.service;

import com.jiralite.backend.config.AuthProperties;
import com.jiralite.backend.domain.RefreshToken;
import com.jiralite.backend.dto.RotateResult;
import com.jiralite.backend.exception.InvalidRefreshTokenException;
import com.jiralite.backend.mapper.RefreshTokenMapper;
import com.jiralite.backend.security.RefreshTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private final RefreshTokenMapper refreshTokenMapper;
    private final RefreshTokenProvider refreshTokenProvider;
    private final AuthProperties authProperties;
    private final RefreshTokenRevocationService refreshTokenRevocationService;

    public String issue(Long userId) {
        UUID familyId = UUID.randomUUID();

        return issue(userId, familyId);
    }

    private String issue(Long userId, UUID familyId) {
        String rawToken = refreshTokenProvider.createToken();
        Long ttlSeconds = authProperties.refreshTokenExpiration().toSeconds();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setTokenHash(refreshTokenProvider.hash(rawToken));
        refreshToken.setFamilyId(familyId);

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
            refreshTokenRevocationService.revokeFamily(refreshToken.getFamilyId());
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

    @Transactional
    public RotateResult rotate(String rawToken) {
        RefreshToken row = findLiving(rawToken);
        markUsed(row.getId());

        String newRawToken = issue(row.getUserId(), row.getFamilyId());
        Long userId = row.getUserId();

        return new RotateResult(newRawToken, userId);
    }

    public void revoke(String rawToken) {
        if (rawToken == null) {
            log.info("logout: not exist cookie");
            return;
        }
        String tokenHash = refreshTokenProvider.hash(rawToken);
        RefreshToken refreshToken = refreshTokenMapper.findByTokenHash(tokenHash);
        if (refreshToken == null) {
            log.info("logout: not found");
            return;
        }

        int hang = refreshTokenMapper.revokeFamily(refreshToken.getFamilyId());

        String reason;
        if (refreshToken.getRevokedAt() != null) {
            reason = "revoked";
        }
        else if (refreshToken.getUsedAt() != null) {
            reason = "used";
        }
        else if (refreshToken.isExpired()) {
            reason = "expired";
        }
        else {
            reason = "living";
        }

        log.info("logout: reason={}, familyId={}, revoked={}", reason, refreshToken.getFamilyId(), hang);
    }
}