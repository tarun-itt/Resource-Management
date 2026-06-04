# Project & Resource Management Tool - 10-Day Implementation Plan

This plan details the end-to-end development of the PRM Tool as defined in `PRM_BRD_V4.md`. It covers database adjustments for new V4 requirements, backend REST APIs (Spring Boot), and the console-based client application.

## Open Questions
> [!IMPORTANT]
> - The initial database schema (`V1__initial_schema.sql`) does not have the `manager_id` field on the `employees` table, nor the `total_story_points` on `projects`, nor `story_points` on `milestones`. Should I create a `V2__v4_schema_updates.sql` migration script to apply these changes, or modify the V1 script directly before any deployments?
> - For the Console Client, is there any preference for specific libraries (e.g., `RestTemplate` vs. `WebClient`, or raw `HttpURLConnection`) to interact with the backend APIs?

## Proposed Changes

### Database & Domain Model Updates (BRD V4 specific)

Based on the V4 BRD diff, the following schema/entity updates are necessary:
- **Employee**: Add `manager_id` to link an employee to their specific manager (required for Screen 3.1.4 and scoping Manager views).
- **Project**: Add `total_story_points` to track the total scope of the project.
- **Milestone**: Add `story_points` to track progress per milestone.
- **Project/Milestones Queries**: Add derived fields or queries to return `SP Done / Total`.

---

### 10-Day Execution Plan

#### **Day 1: Schema Migration & Backend Setup**
- Update database schema (V1/V2 Flyway scripts) to incorporate V4 BRD fields (`manager_id`, `story_points`, `total_story_points`).
- Update all corresponding JPA Entities (`Employee.java`, `Project.java`, `Milestone.java`).
- Refactor existing Repositories and create missing DTOs for the updated models.
- Set up global exception handling and API response standardization.

#### **Day 2: Admin APIs - Users & Employees**
- Implement authentication and JWT token generation APIs.
- Build Admin APIs for User management: Create User (with `force_password_change` flag), View Users, Reset Password, Deactivate.
- Build Admin APIs for Employee management: View, Update, Deactivate, Manage Skills, Assign Manager.

#### **Day 3: Admin APIs - Projects & Allocations**
- Build Admin APIs for Project & Milestone management: Create/Update Project, Manage Milestones, Update Project Details (V4 addition).
- Build Admin API to view all allocations.
- Implement server-side validation rules (e.g., total overlapping allocation ≤ 100%).

#### **Day 4: Manager APIs**
- Build Manager APIs for the Resource Dashboard (scoped strictly to the Manager's team by filtering via `employee.manager_id`).
- Build APIs to allocate resources (Direct Allocation & End Allocation logic).
- Build APIs for `My Projects` and project health tracking.
- Build read-only timesheet APIs for the Manager.

#### **Day 5: Employee APIs & Background Scheduler**
- Build Employee APIs for viewing personal allocations and timesheet history.
- Build Timesheet submission API enforcing constraints (hours ≤ max_weekly_hours * allocation%).
- Implement the Spring `@Scheduled` task to recompute employee statuses (BENCH/ALLOCATED) and auto-flag missed timesheets.

#### **Day 6: Console Client Bootstrap & Auth**
- Initialize the `prm-client` project (Maven setup, HTTP client configurations).
- Implement Console UI engine (Screen navigation, standardized input reading).
- Implement `Screen 1: Login`, JWT token storage in memory.
- Implement `Forced Password Change` workflow on first login.

#### **Day 7: Console Client - Admin Module**
- Implement `Screen 3: Admin Panel`.
- Connect Admin Employee Management screens to backend APIs.
- Connect Admin Project/Milestone Management screens to backend APIs.
- Connect Admin User & System Config screens.

#### **Day 8: Console Client - Manager Module**
- Implement `Screen 4: Manager Menu`.
- Connect Resource Dashboard (with Team Scoping).
- Connect Direct Allocation and End Allocation flows.
- Connect My Projects, Milestones views, and Timesheets view.

#### **Day 9: Console Client - Employee Module**
- Implement `Screen 5: Employee Menu`.
- Build the interactive Timesheet submission flow (Screen 5.1) with activity tag selection.
- Connect My Timesheets and My Allocations views.

#### **Day 10: AI Integration & E2E Testing**
- Integrate LLM Service (Gemini) in the backend to process natural language queries.
- Connect Manager `AI-Assisted Allocation` flow (Skill Match).
- Connect Manager `AI Risk Summary` flow for Projects.
- Perform End-to-End testing of all flows ensuring strict role-based access.

## Verification Plan

### Automated Tests
- `mvn clean test` on `prm-server` to run JUnit and integration tests covering the V4 business rules.
- Test endpoint validations (e.g. allocating over 100% returns `400 Bad Request`).

### Manual Verification
- Start the server and the console client locally.
- Log in as the default Admin to create test users (Manager and Employee).
- Verify Manager visibility scopes work correctly.
- Test a full lifecycle: Admin creates user -> Admin assigns skills -> Manager uses AI to find resource -> Employee logs timesheet -> Manager sees AI risk summary based on timesheet data.
