CREATE TABLE projects (
    id          BIGSERIAL       PRIMARY KEY,
    name        VARCHAR(100)    NOT NULL,
    description VARCHAR(500),
    status      VARCHAR(20)     NOT NULL DEFAULT 'READY',
    start_date  DATE,
    end_date    DATE,
    created_at  TIMESTAMP       NOT NULL DEFAULT NOW()
);

CREATE TABLE tasks (
    id          BIGSERIAL       PRIMARY KEY,
    project_id  BIGINT          NOT NULL REFERENCES projects(id),
    title       VARCHAR(200)    NOT NULL,
    description VARCHAR(1000),
    status      VARCHAR(20)     NOT NULL DEFAULT 'TODO',
    priority    VARCHAR(20)     NOT NULL DEFAULT 'MEDIUM',
    due_date    DATE,
    created_at  TIMESTAMP       NOT NULL DEFAULT NOW()
);