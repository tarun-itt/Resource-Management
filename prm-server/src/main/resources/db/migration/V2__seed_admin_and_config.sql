-- ===================================================================
-- V2__seed_admin_and_config.sql
-- PRM Tool — Seed the default Admin user and System Configuration
-- ===================================================================

-- Default admin account: admin / Admin@1234
-- Password is BCrypt-hashed. The user MUST change it on first login.
INSERT INTO users (username, email, password_hash, full_name, role, is_active, force_password_change)
VALUES (
    'admin',
    'admin@techserve.com',
    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
    'System Administrator',
    'ADMIN',
    TRUE,
    TRUE
);

-- Insert default system configuration row
INSERT INTO system_config (id, llm_provider, llm_api_key, scheduler_interval_hours, max_weekly_hours)
VALUES (1, 'Gemini', NULL, 4, 40);
