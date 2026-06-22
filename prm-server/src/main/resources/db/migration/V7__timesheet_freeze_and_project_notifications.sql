-- ===================================================================
-- V7__timesheet_freeze_and_project_notifications.sql
-- PRM Tool — Timesheet reminder/freeze tracking + project at-risk notification
--
-- Changes:
--   1.  Add reminder_count to timesheets (tracks how many reminders were sent
--       for each MISSED record)
--   2.  Add timesheet_frozen + frozen_at to resource_profiles (freeze flag set
--       after 2 reminders; cleared when manager unblocks the resource)
--   3.  Add at_risk_notified_at to projects (prevents duplicate AT_RISK emails
--       per health cycle — cleared when health returns to a non-AT_RISK state)
-- ===================================================================

-- ─────────────────────────────────────────────────────────────────
--  1. TIMESHEETS — reminder tracking
-- ─────────────────────────────────────────────────────────────────
ALTER TABLE timesheets
    ADD COLUMN IF NOT EXISTS reminder_count INTEGER NOT NULL DEFAULT 0;

-- ─────────────────────────────────────────────────────────────────
--  2. RESOURCE_PROFILES — timesheet freeze
-- ─────────────────────────────────────────────────────────────────
ALTER TABLE resource_profiles
    ADD COLUMN IF NOT EXISTS timesheet_frozen BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS frozen_at        TIMESTAMP;

-- ─────────────────────────────────────────────────────────────────
--  3. PROJECTS — at-risk notification deduplification
-- ─────────────────────────────────────────────────────────────────
ALTER TABLE projects
    ADD COLUMN IF NOT EXISTS at_risk_notified_at TIMESTAMP;
