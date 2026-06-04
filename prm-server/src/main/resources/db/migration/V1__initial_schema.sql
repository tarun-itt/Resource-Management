-- ===================================================================
-- V1__initial_schema.sql
-- PRM Tool — Initial Database Schema
-- Based on PRM_4_ER_v2.puml Entity Relationship Diagram
-- ===================================================================

-- ── Users ─────────────────────────────────────────────────────────
CREATE TABLE users (
    id                    SERIAL PRIMARY KEY,
    username              VARCHAR(50)  NOT NULL UNIQUE,
    email                 VARCHAR(100) NOT NULL UNIQUE,
    password_hash         VARCHAR(255) NOT NULL,
    full_name             VARCHAR(100) NOT NULL,
    role                  VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'MANAGER', 'EMPLOYEE')),
    is_active             BOOLEAN      NOT NULL DEFAULT TRUE,
    force_password_change BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── Employees ─────────────────────────────────────────────────────
CREATE TABLE employees (
    id          SERIAL PRIMARY KEY,
    user_id     INTEGER      NOT NULL UNIQUE REFERENCES users(id),
    manager_id  INTEGER      REFERENCES users(id),
    full_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(100),
    department  VARCHAR(50),
    designation VARCHAR(50),
    status      VARCHAR(20)  NOT NULL DEFAULT 'BENCH' CHECK (status IN ('BENCH', 'ALLOCATED')),
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE
);

-- ── Skills ────────────────────────────────────────────────────────
CREATE TABLE skills (
    id       SERIAL PRIMARY KEY,
    name     VARCHAR(50) NOT NULL UNIQUE,
    category VARCHAR(20) NOT NULL CHECK (category IN ('BACKEND', 'FRONTEND', 'DEVOPS', 'QA', 'OTHER'))
);

-- ── Employee Skills (join table) ──────────────────────────────────
CREATE TABLE employee_skills (
    employee_id       INTEGER     NOT NULL REFERENCES employees(id),
    skill_id          INTEGER     NOT NULL REFERENCES skills(id),
    proficiency_level VARCHAR(20) NOT NULL CHECK (proficiency_level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    PRIMARY KEY (employee_id, skill_id)
);

-- ── Projects ──────────────────────────────────────────────────────
CREATE TABLE projects (
    id                 SERIAL PRIMARY KEY,
    manager_id         INTEGER      REFERENCES users(id),
    name               VARCHAR(100) NOT NULL,
    description        TEXT,
    start_date         DATE         NOT NULL,
    end_date           DATE         NOT NULL,
    status             VARCHAR(20)  NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'ACTIVE', 'ON_HOLD', 'COMPLETED')),
    health             VARCHAR(20)  NOT NULL DEFAULT 'ON_TRACK' CHECK (health IN ('ON_TRACK', 'ATTENTION', 'AT_RISK')),
    total_story_points INTEGER      NOT NULL DEFAULT 0
);

-- ── Milestones ────────────────────────────────────────────────────
CREATE TABLE milestones (
    id           SERIAL PRIMARY KEY,
    project_id   INTEGER      NOT NULL REFERENCES projects(id),
    title        VARCHAR(100) NOT NULL,
    due_date     DATE         NOT NULL,
    story_points INTEGER      NOT NULL DEFAULT 0,
    status       VARCHAR(20)  NOT NULL DEFAULT 'NOT_STARTED' CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'DONE'))
);

-- ── Allocations ───────────────────────────────────────────────────
CREATE TABLE allocations (
    id                SERIAL PRIMARY KEY,
    employee_id       INTEGER NOT NULL REFERENCES employees(id),
    project_id        INTEGER NOT NULL REFERENCES projects(id),
    utilisation_pct   INTEGER NOT NULL CHECK (utilisation_pct BETWEEN 1 AND 100),
    from_date         DATE    NOT NULL,
    to_date           DATE    NOT NULL,
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (from_date < to_date)
);

-- ── Timesheets ────────────────────────────────────────────────────
CREATE TABLE timesheets (
    id           SERIAL PRIMARY KEY,
    employee_id  INTEGER     NOT NULL REFERENCES employees(id),
    week_start   DATE        NOT NULL,
    total_hours  INTEGER     NOT NULL,
    status       VARCHAR(20) NOT NULL CHECK (status IN ('SUBMITTED', 'MISSED')),
    submitted_at TIMESTAMP,
    UNIQUE (employee_id, week_start)
);

-- ── Timesheet Entries ─────────────────────────────────────────────
CREATE TABLE timesheet_entries (
    id            SERIAL PRIMARY KEY,
    timesheet_id  INTEGER NOT NULL REFERENCES timesheets(id) ON DELETE CASCADE,
    project_id    INTEGER NOT NULL REFERENCES projects(id),
    hours_logged  INTEGER NOT NULL,
    activity_tags TEXT    DEFAULT '[]'
);

-- ── System Configuration (single-row table) ──────────────────────
CREATE TABLE system_config (
    id                       INTEGER PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    llm_provider             VARCHAR(50)  DEFAULT 'Gemini',
    llm_api_key              VARCHAR(255),
    scheduler_interval_hours INTEGER      DEFAULT 4,
    max_weekly_hours         INTEGER      DEFAULT 40
);

-- ── Indexes for common query patterns ─────────────────────────────
CREATE INDEX idx_employees_user_id    ON employees(user_id);
CREATE INDEX idx_employees_manager_id ON employees(manager_id);
CREATE INDEX idx_employees_status     ON employees(status);
CREATE INDEX idx_employees_department ON employees(department);

CREATE INDEX idx_projects_manager_id  ON projects(manager_id);

CREATE INDEX idx_allocations_employee ON allocations(employee_id, is_active);
CREATE INDEX idx_allocations_project  ON allocations(project_id, is_active);
CREATE INDEX idx_allocations_dates    ON allocations(from_date, to_date);

CREATE INDEX idx_milestones_project   ON milestones(project_id);

CREATE INDEX idx_timesheets_employee  ON timesheets(employee_id);
CREATE INDEX idx_timesheets_week      ON timesheets(week_start);

CREATE INDEX idx_ts_entries_timesheet ON timesheet_entries(timesheet_id);
