-- 로그인 식별자를 email에서 login_id로 옮긴다.

-- 기존 행에 채울 값이 없으므로 NULL 허용으로 먼저 추가한다.
ALTER TABLE users ADD COLUMN login_id VARCHAR(30);

-- PK에서 유도해 백필한다. id가 유일하므로 아래 UNIQUE 제약을 반드시 만족한다.
UPDATE users SET login_id = 'user' || id WHERE login_id IS NULL;

ALTER TABLE users ALTER COLUMN login_id SET NOT NULL;

ALTER TABLE users ADD CONSTRAINT users_login_id_key UNIQUE (login_id);

-- email은 더 이상 로그인 식별자가 아니다.
ALTER TABLE users DROP CONSTRAINT users_email_key;

ALTER TABLE users ALTER COLUMN email DROP NOT NULL;
