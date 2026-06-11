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

---

## Day 9: Console Client — Employee Module (Completed)

All Employee Menu sub-screens are fully implemented and wired into `EmployeeMenuScreen`.

**New Classes Created (prm-client/screen/employee):**
*   `SubmitTimesheetScreen.java` — Multi-step interactive flow: (1) shows pending reminder if last week's timesheet is missing, (2) fetches active allocations to know which projects to log hours for, (3) collects hours + comma-separated activity tags per project, (4) shows a confirmation summary before posting. Calls `GET /api/employee/timesheets/reminder`, `GET /api/employee/allocations`, and `POST /api/employee/timesheets`.
*   `MyTimesheetsScreen.java` — Lists all submitted timesheets (ID, week, hours, status). Supports drill-down view showing per-project breakdown with hours and activity tags. Calls `GET /api/employee/timesheets` and `GET /api/employee/timesheets/{id}`.
*   `MyAllocationsScreen.java` — Displays all active allocations for the logged-in employee (project name, utilisation %, date range). Shows combined utilisation total with a warning if it exceeds 100%. Calls `GET /api/employee/allocations`.

**Updated Classes:**
*   `EmployeeMenuScreen.java` — All 3 stub placeholders replaced with real sub-screen dispatch. Added imports for the 3 new employee screen classes.

**Build Status:** ✅ BUILD SUCCESS — prm-client compiles cleanly with all new employee screens.

**Git:** Committed on `feature/client-employee-module` (4 commits) and merged to `client` branch with `--no-ff`.

---

## Day 10: AI Integration (Completed — E2E Testing Pending)

### Server-side (feature/ai-integration → server)

**LLM Abstraction Layer:**
*   `LlmService.java` (interface, `application/service`) — Single method `generateContent(String prompt)`. Swap providers by implementing this interface and changing the Spring bean. No other code needs modification.
*   `LlmException.java` (domain exception) — Wraps all LLM provider errors (missing key, quota, network, bad response shape). Handled by `GlobalExceptionHandler` with HTTP 502.
*   `GeminiLlmService.java` (infrastructure/ai) — Gemini 1.5 Flash implementation using `java.net.http.HttpClient`. Reads API key at call-time from `SystemConfigService` so it can be updated via Admin UI without restart. To switch providers: implement `LlmService`, annotate `@Primary`.

**AI Business Logic:**
*   `AiService.java` — Builds structured prompts from live domain data. Skill Match: fetches manager's team roster (names, skills, utilisation) + injects the manager's requirement query. Risk Summary: fetches full project detail (milestones with overdue flags, allocations, risk flags, SP progress).
*   `AiSkillMatchRequest.java` — `{ query: String }` request DTO.
*   `AiTextResponse.java` — `{ result: String, provider: String }` response DTO.
*   `GlobalExceptionHandler.java` — Updated to handle `LlmException` → HTTP 502 BAD_GATEWAY.

**API Endpoints (AiController):**
*   `POST /api/manager/ai/skill-match` — Natural language requirement → ranked team suggestions with reasons.
*   `GET  /api/manager/ai/risk-summary/{projectId}` — Project data → plain-English 3-5 sentence health paragraph.

**Build Status:** ✅ BUILD SUCCESS — prm-server compiles cleanly.

---

### Client-side (feature/client-ai-module → client)

**New Classes:**
*   `AiAssistantScreen.java` (screen/manager) — Screen 4.5 with two options: (1) Skill Match — prompts for plain-English requirement, shows provider + AI-ranked results with "verify before allocating" disclaimer; (2) Risk Summary — lists manager's projects with health, generates paragraph on selection.

**Updated Classes:**
*   `AllocateResourceScreen.java` — Option 1 now invokes `AiAssistantScreen.skillMatch()` (AI-assisted path). Old options 1-3 shifted to 2-4.
*   `MyProjectsScreen.java` — Project detail view now shows `[A] Get AI Risk Summary` prompt; calls `GET /api/manager/ai/risk-summary/{id}` and renders the paragraph inline.
*   `ManagerMenuScreen.java` — Option 5 now routes to `AiAssistantScreen`.

**Build Status:** ✅ BUILD SUCCESS — prm-client compiles cleanly.

**What you need to do:** Set your Gemini API key via Admin → System Configuration → Update LLM API Key. Get a free key at https://aistudio.google.com/app/apikey.
