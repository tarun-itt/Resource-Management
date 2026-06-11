-- ===================================================================
-- V3__soft_delete_skills_milestones.sql
-- Replace hard-deletes with soft-deletes on employee_skills and milestones.
-- ===================================================================

-- Allow a removed skill association to be retained for audit purposes.
ALTER TABLE employee_skills
    ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;

-- Allow a cancelled/removed milestone to be retained for audit purposes.
ALTER TABLE milestones
    ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;
