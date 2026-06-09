# PRM Tool — 10-Day Implementation Task List

## Day 1: Schema Migration & Backend Setup
- [x] Update V1 schema with V4 fields (manager_id, story_points, total_story_points)
- [x] Update JPA entities (Employee, Project, Milestone)
- [x] Update domain models
- [x] Update mappers
- [x] Refactor repositories / add missing DTOs
- [x] Set up global exception handling & API response standardization

## Day 2: Admin APIs — Users & Employees
- [x] Auth APIs (login, JWT, forced password change)
- [x] User CRUD APIs (Create, View All, Reset Password, Deactivate, Reactivate)
- [x] Employee CRUD APIs (View All, Update, Deactivate)
- [x] Employee Skills APIs (Add, Update proficiency, Remove)
- [x] Assign Manager API
- [x] System Configuration API (View + Update)

## Day 3: Admin APIs — Projects & Allocations
- [ x] Project CRUD APIs (Create, View All, Update Details)
- [ x] Milestone APIs (Add, Update Status, List by Project)
- [x ] View All Allocations API (Admin)
- [x ] Allocation validation rules (≤100% overlap check)

## Day 4: Manager APIs
- [x] Resource Dashboard API (team-scoped)
- [x] Allocate Resource API (direct allocation)
- [x] End Allocation API
- [x] My Projects API + project health
- [x] Manager Timesheet view API (read-only, team-scoped)

## Day 5: Employee APIs & Scheduler
- [x] View My Allocations API
- [x] Timesheet submission API (with validation)
- [x] View My Timesheets API
- [x] Background scheduler (status recomputation, missed timesheet flagging)

## Day 6: Console Client Bootstrap & Auth
- [x] Maven setup, HTTP client config
- [x] Console UI engine (screen navigation, input handling)
- [x] Screen 1: Login flow
- [x] Forced Password Change screen

## Day 7: Console Client — Admin Module
- [x] Admin Panel menu
- [x] Employee management screens
- [x] Project/Milestone management screens
- [x] User management & System Config screens

## Day 8: Console Client — Manager Module
- [x] Manager Menu
- [x] Resource Dashboard
- [x] Allocate Resource (direct + end allocation)
- [x] My Projects + Timesheets view

## Day 9: Console Client — Employee Module
- [x] Employee Menu
- [x] Submit Timesheet (interactive flow with activity tags)
- [x] View My Timesheets + View My Allocations

## Day 10: AI Integration & E2E Testing
- [x] LLM service integration (Gemini)
- [x] AI Skill Match flow
- [x] AI Risk Summary flow
- [ ] End-to-end testing across all roles
