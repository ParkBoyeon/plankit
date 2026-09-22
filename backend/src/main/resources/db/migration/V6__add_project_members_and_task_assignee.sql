-- Project 멤버십과 Task 담당자.
-- 소유자는 project_members 에 넣지 않는다. 소유자의 단일 진실은 projects.owner_id 다.
-- 참여자(participant) = 소유자 ∪ 멤버.

CREATE TABLE project_members (
    project_id  BIGINT      NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    created_at  TIMESTAMP   NOT NULL DEFAULT NOW(),
    PRIMARY KEY (project_id, user_id)
);

-- PK (project_id, user_id) 가 project_id 조회를 덮는다. "내가 멤버인 Project" 조회용으로 user_id 를 따로 둔다.
CREATE INDEX idx_project_members_user_id ON project_members(user_id);

-- 담당자는 선택 항목이다. 참여자만 담당자가 될 수 있다는 규칙은 서비스에서 검사한다
-- (DB 제약으로 표현하려면 소유자와 멤버를 한 테이블에 모아야 해 owner_id 와 진실이 두 벌이 된다).
ALTER TABLE tasks ADD COLUMN assignee_id BIGINT REFERENCES users(id);

CREATE INDEX idx_tasks_assignee_id ON tasks(assignee_id);

-- V1 부터 없던 인덱스. Project 필터 / Ownership JOIN 이 모두 project_id 로 거른다.
CREATE INDEX idx_tasks_project_id ON tasks(project_id);
