# Implementation Context

This document tracks the implementation progress for the Project and Resource Management (PRM) Tool based on the 10-Day Implementation Plan.

## Day 1: Schema Migration & Backend Setup (Completed)

The foundational backend structures and database schema were updated to comply with the V4 BRD requirements.

**Database Schema Updates:**
*   Modified `V1__initial_schema.sql` to include:
    *   `manager_id` in the `employees` table (FK to `users(id)`).
    *   `total_story_points` in the `projects` table.
    *   `story_points` in the `milestones` table.
*   Added `idx_employees_manager_id` index.
*   Created `V2__seed_admin_user.sql` to bootstrap the initial admin user and system configuration.

**Domain Model Updates:**
*   `Employee.java`: Added `managerId` field and accessors.
*   `Project.java`: Added `totalStoryPoints` field and accessors.
*   `Milestone.java`: Added `storyPoints` field and accessors.

**JPA Entity Updates:**
*   `EmployeeJpaEntity.java`: Added `managerId` column mapping.
*   `ProjectJpaEntity.java`: Added `totalStoryPoints` column mapping.
*   `MilestoneJpaEntity.java`: Added `storyPoints` column mapping.

**Mapper Updates:**
*   Updated `EmployeeMapper`, `ProjectMapper`, and `MilestoneMapper` to convert the new fields between domain and JPA entities.

**Repository Layer Updates:**
*   `EmployeeRepository.java`: Added `findByManagerId` method interface.
*   `EmployeeSpringDataRepository.java`: Added `findByManagerIdAndIsActiveTrue` JPA query method.
*   `EmployeeRepositoryAdapter.java`: Implemented the adapter logic for `findByManagerId`.

**Application Layer Setup:**
*   Created `ApiResponse.java` as a standardized DTO wrapper for all API responses.
*   Created `GlobalExceptionHandler.java` to handle domain exceptions (like `ResourceNotFoundException`, `BusinessRuleViolationException`, and `DuplicateResourceException`) and return consistent JSON structures.
*   Created `DuplicateResourceException.java` to handle unique constraint violations.

**Configuration & Build:**
*   Fixed Maven POM dependency versions (`flyway.version` and `spring-boot-maven-plugin`). Removed an invalid `flyway-database-postgresql` dependency.
*   Verified that the project successfully compiles using Maven.

---

## Day 2: Admin APIs — Users & Employees (Completed)

All authentication, user management, employee management, and system configuration APIs are implemented and compile successfully.

**Authentication (AuthService + AuthController):**
*   `POST /api/auth/login` — Validates credentials, returns JWT + `forcePasswordChange` flag.
*   `POST /api/auth/change-password` — Changes the authenticated user's password and clears the force-change flag.

**User Management (UserService + AdminUserController → /api/admin/users):**
*   `POST /api/admin/users` — Create user with uniqueness check on username/email, sets `forcePasswordChange = true`.
*   `GET /api/admin/users` — List all user accounts.
*   `GET /api/admin/users/{id}` — Get single user.
*   `PUT /api/admin/users/{id}/reset-password` — Reset password (forces change on next login).
*   `PUT /api/admin/users/{id}/deactivate` — Soft delete (cannot self-deactivate).
*   `PUT /api/admin/users/{id}/reactivate` — Reactivate a user.

**Employee Management (EmployeeService + AdminEmployeeController → /api/admin/employees):**
*   `GET /api/admin/employees` — List all employees.
*   `GET /api/admin/employees/{id}` — Get single employee.
*   `PUT /api/admin/employees/{id}` — Partial update (fullName, email, department, designation).
*   `PUT /api/admin/employees/{id}/deactivate` — Soft delete employee.
*   `PUT /api/admin/employees/{id}/assign-manager` — Assign a MANAGER-role user as their manager.
*   `GET /api/admin/employees/{id}/skills` — List employee skills.
*   `POST /api/admin/employees/{id}/skills` — Add/update skill (upsert; auto-creates skill if new).
*   `DELETE /api/admin/employees/{id}/skills/{skillId}` — Remove skill.

**System Configuration (SystemConfigService + AdminSystemConfigController → /api/admin/system-config):**
*   `GET /api/admin/system-config` — View current LLM/scheduler config.
*   `PUT /api/admin/system-config` — Update settings (API key only overwritten if non-blank).

**New DTOs Created:**
*   `AssignSkillRequest.java`, `AssignManagerRequest.java`, `ResetPasswordRequest.java`, `UpdateSystemConfigRequest.java`

**Security Update:**
*   `SecurityConfig.java` updated to allow `/api/auth/change-password` for all authenticated roles.

**Build Status:** ✅ BUILD SUCCESS — 90 source files compiled.

---

## Database Configuration & Verification (Completed)

After completing the Day 2 tasks, the database was configured and the application was successfully started.

**Database Setup:**
*   Created PostgreSQL database `prm_db`.
*   Updated `application.properties` with the correct local PostgreSQL credentials (`spring.datasource.password=1234`).

**Flyway Migrations Resolution:**
*   Found a duplicate V2 migration script (`V2__seed_admin_user.sql` and `V2__seed_admin_and_config.sql`).
*   Deleted the duplicate `V2__seed_admin_user.sql` to resolve the Flyway validation error on startup.
*   The `V2__seed_admin_and_config.sql` successfully seeded the bootstrap Admin user (`admin` / `Admin@1234`) and the initial system configuration.

**Server Startup:**
*   Cleaned the Maven target and successfully booted the Spring Boot application.
*   **Status:** 🟢 Server is UP! (Started on port 8080).
*   Verified that Flyway migrations ran and the Tomcat web server initialized correctly.

*Note: A quick live test on `POST /api/auth/login` returned a 400 Bad Request, likely due to Spring Validation constraints or missing headers in the curl test, which will be investigated as part of the integration testing.*

---

## Day 6: Console Client Bootstrap & Auth (Completed)

All console client bootstrap, navigation engine, login flow, and forced password change screen are implemented and tested end-to-end against the live server.

**New Classes Created (prm-client):**
*   `SessionContext.java` — Holds logged-in user state (userId, username, fullName, role) in memory after successful login.
*   `ChangePasswordScreen.java` — Forced password change screen (Screen 1 flow). Blocks access to role menus until the user sets a new password. Calls `POST /api/auth/change-password`.
*   `AdminMenuScreen.java` — Admin Panel menu (Screen 3). Day 7 sub-screens are stubbed with placeholder messages.
*   `ManagerMenuScreen.java` — Manager Menu (Screen 4). Day 8 sub-screens are stubbed.
*   `EmployeeMenuScreen.java` — Employee Menu (Screen 5). Day 9 sub-screens are stubbed.

**Updated Classes:**
*   `LoginScreen.java` — Fixed nested JSON wrapper parsing (`data` field in server response). Added role-based routing to `AdminMenuScreen`, `ManagerMenuScreen`, `EmployeeMenuScreen` after login. Integrated `ChangePasswordScreen` into the forced-change flow.

**Bug Fix:**
*   `V2__seed_admin_and_config.sql` — The BCrypt hash in the seed script did not match `Admin@1234`. Corrected to a valid BCrypt hash so the default admin account works on fresh database installs.

**Build Status:** ✅ BUILD SUCCESS — 10 source files compiled (prm-client).

**Live Test Results (against running server on port 8080):**
*   ✅ Login with wrong password → shows `✗ Login failed: Invalid username or password` and returns to login screen.
*   ✅ Login as `admin` / `Admin@1234` → shows `✓ Login successful. Role: ADMIN`, redirects to `ChangePasswordScreen`.
*   ✅ Forced password change → `Password updated. Welcome! ✓`, redirects to Admin Panel menu.
*   ✅ Admin Panel menu displayed with correct name and timestamp.
*   ✅ Logout from Admin Panel → returns to login screen.
*   ✅ Second login with new password → Admin Panel shown directly (no forced-change step).
*   ✅ Exit option terminates cleanly with `Goodbye!`.

---

## Day 7: Console Client — Admin Module (Completed)

All Admin Panel sub-screens are fully implemented and wired into `AdminMenuScreen`.

**New Classes Created (prm-client/screen/admin):**
*   `ManageEmployeesScreen.java` — View All, Update, Deactivate, Manage Skills (Add/Update proficiency/Remove), Assign Manager. Calls `/api/admin/employees` CRUD + skills endpoints.
*   `ManageProjectsScreen.java` — View All, Create Project, Update Project, Manage Milestones (Add, Update Status, List). Calls `/api/admin/projects` and `/api/admin/milestones` endpoints.
*   `ViewAllocationsScreen.java` — View All Allocations (admin-scoped). Calls `/api/admin/allocations`.
*   `ManageUsersScreen.java` — View All Users, Create User, Reset Password, Deactivate, Reactivate. Calls `/api/admin/users` endpoints.
*   `SystemConfigScreen.java` — View and update system configuration (LLM key, scheduler settings). Calls `/api/admin/system-config`.

**Updated Classes:**
*   `AdminMenuScreen.java` — All 5 stub placeholders replaced with real sub-screen dispatch. Menu options 1–5 now route to the corresponding admin sub-screens.

**Build Status:** ✅ BUILD SUCCESS — prm-client compiles cleanly with all new admin screens.

---

## Day 8: Console Client — Manager Module (Completed)

All Manager Menu sub-screens are fully implemented and wired into `ManagerMenuScreen`.

**New Classes Created (prm-client/screen/manager):**
*   `ResourceDashboardScreen.java` — Team dashboard split into active/bench lists with utilisation %. Drill-down to single employee detail (skills + active allocations). Calls `GET /api/manager/dashboard` and `GET /api/manager/dashboard/employees/{id}`.
*   `AllocateResourceScreen.java` — Allocate employee to project (with validation prompts), end an active allocation (with confirmation), and view all current allocations on a project. Calls `POST /api/manager/allocations`, `PUT /api/manager/allocations/{id}/end`, and `GET /api/manager/allocations/project/{projectId}`.
*   `MyProjectsScreen.java` — List all manager-owned projects with SP Done/Total and health. Drill-down shows milestones (with overdue flag `!`), current allocations, and server-computed risk flags. Calls `GET /api/manager/projects` and `GET /api/manager/projects/{id}`.
*   `TeamTimesheetsScreen.java` — Read-only team timesheet view for current week or any chosen week (Monday-snapped). Shows employee, project, hours, status, and activity tags. Missed entries highlighted as `MISSED`. Calls `GET /api/manager/timesheets?weekStart=YYYY-MM-DD`.

**Updated Classes:**
*   `ManagerMenuScreen.java` — All 4 stub placeholders replaced with real sub-screen dispatch. Added imports for the 4 new manager screen classes.

**Build Status:** ✅ BUILD SUCCESS — prm-client compiles cleanly with all new manager screens.

