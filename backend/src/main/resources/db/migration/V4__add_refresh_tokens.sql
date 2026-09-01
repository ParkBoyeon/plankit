-- 로그인 1회 = 1 family. 재사용 탐지 시 family 단위로 무효화한다.
-- used_at    정상 회전으로 소진됨
-- revoked_at 재사용 탐지 / 로그아웃으로 무효화됨
-- 시각은 기존 테이블과 맞춰 TIMESTAMP(타임존 없음)로 둔다.
-- 대신 만료 판단은 Java 가 아니라 SQL 의 NOW() 로만 한다.

CREATE TABLE refresh_tokens (
            id           BIGSERIAL PRIMARY KEY,
            user_id      BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
            token_hash   CHAR(64) NOT NULL UNIQUE,
            family_id    UUID NOT NULL,
            expires_at   TIMESTAMP NOT NULL,
            used_at      TIMESTAMP,
            revoked_at   TIMESTAMP,
            created_at   TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refresh_tokens_family_id ON refresh_tokens(family_id);
CREATE INDEX idx_refresh_tokens_user_id   ON refresh_tokens(user_id);