package com.jiralite.backend.service;

import com.jiralite.backend.mapper.RefreshTokenMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.transaction.annotation.Propagation.REQUIRES_NEW;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenRevocationService {
    private final RefreshTokenMapper refreshTokenMapper;

    @Transactional(propagation = REQUIRES_NEW)
    public void revokeFamily(UUID familyId) {
        int revoked = refreshTokenMapper.revokeFamily(familyId);
        log.warn("refresh token reuse detected: familyId={}, revoked={}", familyId, revoked);
    }
}
