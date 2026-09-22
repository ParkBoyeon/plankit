-- Task 수정 시각. Updated At 정렬의 기준이다.
-- 값은 애플리케이션 시계가 아니라 SQL 의 NOW() 로만 채운다 (V4 의 만료 판단과 같은 기준).

ALTER TABLE tasks ADD COLUMN updated_at TIMESTAMP;

-- 기존 행은 수정 이력이 없으므로 생성 시각으로 채운다.
UPDATE tasks SET updated_at = created_at WHERE updated_at IS NULL;

ALTER TABLE tasks ALTER COLUMN updated_at SET NOT NULL;
ALTER TABLE tasks ALTER COLUMN updated_at SET DEFAULT NOW();
