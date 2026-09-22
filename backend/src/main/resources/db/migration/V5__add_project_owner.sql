-- Project 에 소유자를 추가한다. Ownership 검사의 기준 컬럼이다.
-- Task 는 소유자를 따로 두지 않고 부모 Project 의 owner_id 를 따른다.

-- 기존 행에 채울 값이 없으므로 NULL 허용으로 먼저 추가한다.
ALTER TABLE projects ADD COLUMN owner_id BIGINT;

-- 기존 Project 는 ADMIN 소유로 백필한다. ADMIN 이 여럿이면 가장 먼저 만든 계정.
-- Project 가 있는데 ADMIN 이 없으면 NULL 이 남아 아래 SET NOT NULL 에서 실패한다.
-- 잘못된 소유자가 조용히 들어가는 것보다 migration 이 멈추는 쪽을 택한다.
UPDATE projects
SET owner_id = (SELECT MIN(id) FROM users WHERE role = 'ADMIN')
WHERE owner_id IS NULL;

ALTER TABLE projects ALTER COLUMN owner_id SET NOT NULL;

-- ON DELETE 는 지정하지 않는다(기본 NO ACTION = Project 를 가진 사용자는 삭제 거부).
-- 사용자 삭제 기능이 아직 없고, CASCADE 면 사용자 하나를 지울 때 Project / Task 가 연쇄로 사라진다.
ALTER TABLE projects
    ADD CONSTRAINT projects_owner_id_fkey FOREIGN KEY (owner_id) REFERENCES users(id);

-- PostgreSQL 은 FK 에 인덱스를 자동으로 만들지 않는다. "내 Project 목록" 조회가 owner_id 로 거른다.
CREATE INDEX idx_projects_owner_id ON projects(owner_id);
