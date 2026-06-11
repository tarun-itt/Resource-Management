-- ===================================================================
-- V4__schema_refactor.sql
-- PRM Tool — Schema refactor per updated ER diagram
--
-- Changes summary:
--   1.  Create departments table
--   2.  Add department_id, designation, password_expires_at to users
--   3.  Remove role, force_password_change from users
--   4.  Create roles, user_roles, permissions, role_permissions tables
--   5.  Create resource_profiles table (replaces employees)
--   6.  Create user_skills table (replaces employee_skills)
--   7.  Migrate allocations.employee_id  → user_id
--   8.  Migrate timesheets.employee_id   → user_id
--   9.  Add created_by / created_at to allocations
--  10.  Add health_updated_at / created_by / created_at / updated_at to projects
--  11.  Add CHECK constraint to skills.category
--  12.  Rebuild system_config as key-value store
--  13.  Drop old tables: employees, employee_skills
-- ===================================================================

-- ─────────────────────────────────────────────────────────────────
--  1. DEPARTMENTS
-- ─────────────────────────────────────────────────────────────────
CREATE TABLE departments (
    id   SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

-- Seed distinct non-null departments from the old employees table
INSERT INTO departments (name)
SELECT DISTINCT department
FROM   employees
WHERE  department IS NOT NULL
ORDER  BY department;

-- ─────────────────────────────────────────────────────────────────
--  2. EXTEND USERS TABLE
-- ─────────────────────────────────────────────────────────────────
ALTER TABLE users
    ADD COLUMN department_id      INTEGER REFERENCES departments(id),
    ADD COLUMN designation        VARCHAR(50),
    ADD COLUMN password_expires_at TIMESTAMP;

-- Back-fill department_id and designation from employees
UPDATE users u
SET    department_id = (
           SELECT d.id
           FROM   departments d
           JOIN   employees e ON e.department = d.name
           WHERE  e.user_id = u.id
           LIMIT  1
       ),
       designation = (
           SELECT e.designation
           FROM   employees e
           WHERE  e.user_id = u.id
           LIMIT  1
       );

-- Set password_expires_at:
--   • Users who still need to change → NOW()  (triggers force-change)
--   • Users who already changed      → far future (no forced change)
UPDATE users
SET password_expires_at = CASE
    WHEN force_password_change = TRUE THEN NOW()
    ELSE '2999-12-31 23:59:59'::TIMESTAMP
END;

ALTER TABLE users
    ALTER COLUMN password_expires_at SET NOT NULL;

-- ─────────────────────────────────────────────────────────────────
--  3. ROLES, USER_ROLES, PERMISSIONS, ROLE_PERMISSIONS
-- ─────────────────────────────────────────────────────────────────
CREATE TABLE roles (
    id   SERIAL PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE
);

INSERT INTO roles (name) VALUES ('ADMIN'), ('MANAGER'), ('EMPLOYEE');

CREATE TABLE user_roles (
    id         SERIAL PRIMARY KEY,
    user_id    INTEGER   NOT NULL REFERENCES users(id),
    role_id    INTEGER   NOT NULL REFERENCES roles(id),
    granted_at TIMESTAMP NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMP,
    granted_by INTEGER   REFERENCES users(id),
    revoked_by INTEGER   REFERENCES users(id)
);

-- Migrate existing role assignments from users.role
INSERT INTO user_roles (user_id, role_id, granted_at, granted_by)
SELECT u.id, r.id, u.created_at, NULL
FROM   users u
JOIN   roles r ON r.name = u.role;

CREATE TABLE permissions (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL UNIQUE,
    description VARCHAR(200)
);

INSERT INTO permissions (name, description) VALUES
    ('MANAGE_USERS',          'Create, update, deactivate user accounts'),
    ('MANAGE_EMPLOYEES',      'Update employee profiles and skills'),
    ('MANAGE_PROJECTS',       'Create and update projects and milestones'),
    ('MANAGE_ALLOCATIONS',    'Create and close resource allocations'),
    ('MANAGE_SYSTEM_CONFIG',  'Update LLM provider and scheduler settings'),
    ('VIEW_ALL_ALLOCATIONS',  'View the company-wide allocation matrix'),
    ('VIEW_TEAM',             'View team dashboard and resource statuses'),
    ('VIEW_TEAM_TIMESHEETS',  'Read team submitted timesheets'),
    ('SUBMIT_TIMESHEET',      'Submit weekly timesheets'),
    ('VIEW_OWN_HISTORY',      'View own allocations and timesheet history');

CREATE TABLE role_permissions (
    role_id       INTEGER NOT NULL REFERENCES roles(id),
    permission_id INTEGER NOT NULL REFERENCES permissions(id),
    PRIMARY KEY (role_id, permission_id)
);

-- Admin
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM   roles r, permissions p
WHERE  r.name = 'ADMIN'
  AND  p.name IN ('MANAGE_USERS','MANAGE_EMPLOYEES','MANAGE_PROJECTS',
                  'MANAGE_ALLOCATIONS','MANAGE_SYSTEM_CONFIG','VIEW_ALL_ALLOCATIONS');

-- Manager
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM   roles r, permissions p
WHERE  r.name = 'MANAGER'
  AND  p.name IN ('MANAGE_ALLOCATIONS','MANAGE_PROJECTS',
                  'VIEW_TEAM','VIEW_TEAM_TIMESHEETS','VIEW_ALL_ALLOCATIONS');

-- Employee
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM   roles r, permissions p
WHERE  r.name = 'EMPLOYEE'
  AND  p.name IN ('SUBMIT_TIMESHEET','VIEW_OWN_HISTORY');

-- ─────────────────────────────────────────────────────────────────
--  4. RESOURCE PROFILES  (replaces employees for resource-specific data)
-- ─────────────────────────────────────────────────────────────────
CREATE TABLE resource_profiles (
    user_id              INTEGER PRIMARY KEY REFERENCES users(id),
    manager_id           INTEGER REFERENCES users(id),
    availability_status  VARCHAR(20) NOT NULL DEFAULT 'BENCH'
                             CHECK (availability_status IN ('BENCH','ALLOCATED')),
    availability_updated_at TIMESTAMP
);

INSERT INTO resource_profiles (user_id, manager_id, availability_status, availability_updated_at)
SELECT e.user_id,
       e.manager_id,
       CASE WHEN e.status = 'ALLOCATED' THEN 'ALLOCATED' ELSE 'BENCH' END,
       NOW()
FROM   employees e
WHERE  e.is_active = TRUE;

CREATE INDEX idx_resource_profiles_manager ON resource_profiles(manager_id);
CREATE INDEX idx_resource_profiles_status  ON resource_profiles(availability_status);

-- ─────────────────────────────────────────────────────────────────
--  5. USER_SKILLS  (replaces employee_skills, references users directly)
-- ─────────────────────────────────────────────────────────────────
CREATE TABLE user_skills (
    user_id           INTEGER     NOT NULL REFERENCES users(id),
    skill_id          INTEGER     NOT NULL REFERENCES skills(id),
    proficiency_level VARCHAR(20) NOT NULL
                          CHECK (proficiency_level IN ('BEGINNER','INTERMEDIATE','ADVANCED')),
    is_active         BOOLEAN     NOT NULL DEFAULT TRUE,
    PRIMARY KEY (user_id, skill_id)
);

INSERT INTO user_skills (user_id, skill_id, proficiency_level, is_active)
SELECT e.user_id, es.skill_id, es.proficiency_level, es.is_active
FROM   employee_skills es
JOIN   employees e ON es.employee_id = e.id;

-- ─────────────────────────────────────────────────────────────────
--  6. ALLOCATIONS: employee_id  →  user_id + audit columns
-- ─────────────────────────────────────────────────────────────────
ALTER TABLE allocations
    ADD COLUMN user_id    INTEGER REFERENCES users(id),
    ADD COLUMN created_by INTEGER REFERENCES users(id),
    ADD COLUMN created_at TIMESTAMP;

UPDATE allocations a
SET    user_id    = (SELECT e.user_id FROM employees e WHERE e.id = a.employee_id),
       created_at = NOW();

ALTER TABLE allocations ALTER COLUMN user_id SET NOT NULL;

ALTER TABLE allocations DROP COLUMN employee_id;

DROP INDEX IF EXISTS idx_allocations_employee;
CREATE INDEX idx_allocations_user ON allocations(user_id, is_active);

-- ─────────────────────────────────────────────────────────────────
--  7. TIMESHEETS: employee_id  →  user_id
-- ─────────────────────────────────────────────────────────────────
ALTER TABLE timesheets
    ADD COLUMN user_id INTEGER REFERENCES users(id);

UPDATE timesheets t
SET    user_id = (SELECT e.user_id FROM employees e WHERE e.id = t.employee_id);

ALTER TABLE timesheets ALTER COLUMN user_id SET NOT NULL;

ALTER TABLE timesheets DROP COLUMN employee_id;

-- Rebuild unique constraint with new column name
ALTER TABLE timesheets
    DROP CONSTRAINT IF EXISTS timesheets_employee_id_week_start_key;
ALTER TABLE timesheets
    ADD  CONSTRAINT timesheets_user_id_week_start_key UNIQUE (user_id, week_start);

DROP INDEX IF EXISTS idx_timesheets_employee;
CREATE INDEX idx_timesheets_user ON timesheets(user_id);

-- ─────────────────────────────────────────────────────────────────
--  8. PROJECTS: add missing audit / health columns
-- ─────────────────────────────────────────────────────────────────
ALTER TABLE projects
    ADD COLUMN IF NOT EXISTS health_updated_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS created_by        INTEGER REFERENCES users(id),
    ADD COLUMN IF NOT EXISTS created_at        TIMESTAMP DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS updated_at        TIMESTAMP;

-- ─────────────────────────────────────────────────────────────────
--  9. SKILLS: category CHECK constraint already exists from V1
--     (inline CHECK in CREATE TABLE is named skills_category_check
--      by PostgreSQL automatically — no action needed here)
-- ─────────────────────────────────────────────────────────────────

-- ─────────────────────────────────────────────────────────────────
-- 10. SYSTEM_CONFIG: rebuild as key-value store
-- ─────────────────────────────────────────────────────────────────
-- Capture current values before dropping the old table
CREATE TEMP TABLE _sc_backup AS
    SELECT llm_provider,
           llm_api_key,
           scheduler_interval_hours,
           max_weekly_hours
    FROM   system_config
    LIMIT  1;

DROP TABLE system_config;

CREATE TABLE system_config (
    key        VARCHAR(50) PRIMARY KEY,
    value      TEXT        NOT NULL,
    updated_at TIMESTAMP,
    updated_by INTEGER REFERENCES users(id)
);

INSERT INTO system_config (key, value)
SELECT 'llm_provider',              COALESCE(llm_provider, 'Gemini')         FROM _sc_backup;
INSERT INTO system_config (key, value)
SELECT 'llm_api_key',               COALESCE(llm_api_key,  '')               FROM _sc_backup;
INSERT INTO system_config (key, value)
SELECT 'scheduler_interval_hours',  COALESCE(scheduler_interval_hours::TEXT, '4')  FROM _sc_backup;
INSERT INTO system_config (key, value)
SELECT 'max_weekly_hours',          COALESCE(max_weekly_hours::TEXT, '40')   FROM _sc_backup;

DROP TABLE _sc_backup;

-- ─────────────────────────────────────────────────────────────────
-- 11. DROP OLD TABLES
-- ─────────────────────────────────────────────────────────────────
DROP TABLE employee_skills;
DROP TABLE employees;

-- ─────────────────────────────────────────────────────────────────
-- 12. REMOVE DEPRECATED COLUMNS FROM USERS
-- ─────────────────────────────────────────────────────────────────
ALTER TABLE users
    DROP COLUMN role,
    DROP COLUMN force_password_change;

-- ─────────────────────────────────────────────────────────────────
-- 13. DROP STALE INDEXES FROM EMPLOYEES (already done by DROP TABLE,
--     but explicit drops are harmless if run on a cleaned schema)
-- ─────────────────────────────────────────────────────────────────
DROP INDEX IF EXISTS idx_employees_user_id;
DROP INDEX IF EXISTS idx_employees_manager_id;
DROP INDEX IF EXISTS idx_employees_status;
DROP INDEX IF EXISTS idx_employees_department;
