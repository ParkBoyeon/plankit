package com.jiralite.backend.mapper;

import com.jiralite.backend.domain.RefreshToken;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.UUID;

@Mapper
public interface RefreshTokenMapper {
    void insert(
            @Param("token") RefreshToken token,
            @Param("ttlSeconds") long ttlSeconds
    );

    RefreshToken findByTokenHash(@Param("tokenHash") String tokenHash);

    int markUsed(@Param("id") Long id);

    int revokeFamily(@Param("familyId") UUID familyId);
}
