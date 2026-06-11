package com.prm;

import com.prm.infrastructure.config.EmployeeStatusScheduler;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration tests for the PRM Tool REST API.
 *
 * Tests run against the REAL PostgreSQL database (localhost:5432/prm_db).
 * Each test class run uses a unique suffix so multiple runs don't conflict.
 *
 * Covered flows:
 *   T1  Admin login
 *   T2  Admin creates manager user via API
 *   T3  Admin creates employee user via API
 *   T4  Admin creates project via API
 *   T5  Manager login
 *   T6  Manager views resource dashboard (team scoped)
 *   T7  Manager allocates employee to project
 *   T8  Employee login
 *   T9  Employee views own allocations
 *   T10 Employee submits weekly timesheet
 *   T11 Manager views team timesheets
 *   T12 Over-allocation is rejected (100% cap)
 *   T13 Employee cannot call manager APIs (403)
 *   T14 Unauthenticated call is rejected (401/403)
 *   T15 Manager views project detail with milestone and risk flags
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PrmEndToEndTest {

    // ── Shared state across ordered tests ─────────────────────────────────
    private String adminToken;
    private String managerToken;
    private String employeeToken;
    private Integer testAdminUserId;
    private Integer testManagerUserId;
    private Integer testEmployeeUserId;
    private Integer testEmployeeProfileId;
    private Integer testProjectId;
    private Integer testAllocationId;

    /** Unique suffix keeps test data isolated across multiple test runs. */
    private final String SUFFIX = String.valueOf(System.currentTimeMillis() % 1_000_000);

    /** BCrypt hash of "Admin@1234" — used for all test accounts. */
    private static final String PW_HASH =
            "$2a$10$u4NGzDUfrQN/Y5Pbrp7hy.vfntEolCjc9GZKclYZCq5GrKxayvH9.";
    private static final String PW_PLAIN = "Admin@1234";

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private JdbcTemplate jdbc;

    /** Mock the scheduler so it does not mutate test data mid-test. */
    @MockBean
    private EmployeeStatusScheduler scheduler;

    // ── Test data setup / teardown ─────────────────────────────────────────

    @BeforeAll
    void insertTestData() {
        // Test admin user — password_expires_at far in the future so login works directly
        testAdminUserId = jdbc.queryForObject(
                "INSERT INTO users (username, email, password_hash, full_name, is_active, created_at, password_expires_at) " +
                "VALUES (?, ?, ?, ?, TRUE, NOW(), '2999-12-31'::TIMESTAMP) RETURNING id",
                Integer.class,
                "t_adm_" + SUFFIX, "tadm" + SUFFIX + "@prm.test", PW_HASH,
                "Test Admin " + SUFFIX);
        jdbc.update("INSERT INTO user_roles (user_id, role_id, granted_at) " +
                "VALUES (?, (SELECT id FROM roles WHERE name = 'ADMIN'), NOW())", testAdminUserId);

        // Test manager user
        testManagerUserId = jdbc.queryForObject(
                "INSERT INTO users (username, email, password_hash, full_name, is_active, created_at, password_expires_at) " +
                "VALUES (?, ?, ?, ?, TRUE, NOW(), '2999-12-31'::TIMESTAMP) RETURNING id",
                Integer.class,
                "t_mgr_" + SUFFIX, "tmgr" + SUFFIX + "@prm.test", PW_HASH,
                "Test Manager " + SUFFIX);
        jdbc.update("INSERT INTO user_roles (user_id, role_id, granted_at) " +
                "VALUES (?, (SELECT id FROM roles WHERE name = 'MANAGER'), NOW())", testManagerUserId);

        // Test employee user
        testEmployeeUserId = jdbc.queryForObject(
                "INSERT INTO users (username, email, password_hash, full_name, is_active, created_at, password_expires_at) " +
                "VALUES (?, ?, ?, ?, TRUE, NOW(), '2999-12-31'::TIMESTAMP) RETURNING id",
                Integer.class,
                "t_emp_" + SUFFIX, "temp" + SUFFIX + "@prm.test", PW_HASH,
                "Test Employee " + SUFFIX);
        jdbc.update("INSERT INTO user_roles (user_id, role_id, granted_at) " +
                "VALUES (?, (SELECT id FROM roles WHERE name = 'EMPLOYEE'), NOW())", testEmployeeUserId);

        // resource_profiles entry for the test employee (managed by the test manager)
        // In the new schema, userId IS the profile id
        jdbc.update(
                "INSERT INTO resource_profiles (user_id, manager_id, availability_status, availability_updated_at) " +
                "VALUES (?, ?, 'BENCH', NOW())",
                testEmployeeUserId, testManagerUserId);
        testEmployeeProfileId = testEmployeeUserId;  // userId == profileId in new schema

        // Test project owned by the test manager
        testProjectId = jdbc.queryForObject(
                "INSERT INTO projects (manager_id, name, description, start_date, end_date, status, health, total_story_points) " +
                "VALUES (?, ?, 'E2E integration test project', '2026-01-01', '2027-12-31', 'ACTIVE', 'ON_TRACK', 100) RETURNING id",
                Integer.class,
                testManagerUserId, "E2E Project " + SUFFIX);

        // A milestone on the project
        jdbc.update(
                "INSERT INTO milestones (project_id, title, due_date, story_points, status) VALUES (?, ?, '2026-09-30', 50, 'IN_PROGRESS')",
                testProjectId, "MVP Milestone " + SUFFIX);
    }

    @AfterAll
    void cleanUpTestData() {
        if (testEmployeeProfileId != null) {
            jdbc.update("DELETE FROM timesheet_entries WHERE timesheet_id IN " +
                        "(SELECT id FROM timesheets WHERE user_id = ?)", testEmployeeProfileId);
            jdbc.update("DELETE FROM timesheets WHERE user_id = ?", testEmployeeProfileId);
            jdbc.update("DELETE FROM allocations WHERE user_id = ?", testEmployeeProfileId);
            jdbc.update("DELETE FROM resource_profiles WHERE user_id = ?", testEmployeeProfileId);
        }
        if (testProjectId != null) {
            jdbc.update("DELETE FROM milestones WHERE project_id = ?", testProjectId);
            jdbc.update("DELETE FROM projects WHERE id = ?", testProjectId);
        }
        // Delete user_roles before users (FK constraint)
        for (Integer uid : new Integer[]{testEmployeeUserId, testManagerUserId, testAdminUserId}) {
            if (uid != null) {
                jdbc.update("DELETE FROM user_roles WHERE user_id = ?", uid);
                jdbc.update("DELETE FROM users WHERE id = ?", uid);
            }
        }
    }

    // ── HTTP helpers ───────────────────────────────────────────────────────

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private HttpHeaders bearerHeaders(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> data(ResponseEntity<Map> response) {
        assertThat(response.getBody()).isNotNull();
        return (Map<String, Object>) response.getBody().get("data");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> dataList(ResponseEntity<Map> response) {
        assertThat(response.getBody()).isNotNull();
        return (List<Map<String, Object>>) response.getBody().get("data");
    }

    // ── T1: Admin login ────────────────────────────────────────────────────

    @Test
    @Order(1)
    @DisplayName("T1 — Admin can log in")
    void adminLogin() {
        ResponseEntity<Map> resp = rest.postForEntity(
                url("/api/auth/login"),
                Map.of("username", "t_adm_" + SUFFIX, "password", PW_PLAIN),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = data(resp);
        assertThat(body.get("token")).isNotNull();
        assertThat(body.get("role")).isEqualTo("ADMIN");
        adminToken = (String) body.get("token");
    }

    // ── T2: Admin creates manager user via API ─────────────────────────────

    @Test
    @Order(2)
    @DisplayName("T2 — Admin creates a new Manager user via the API")
    void adminCreatesManagerUser() {
        assertThat(adminToken).as("adminToken must be set by T1").isNotBlank();

        Map<String, Object> body = Map.of(
                "fullName", "API Manager " + SUFFIX,
                "email", "apimgr" + SUFFIX + "@prm.test",
                "username", "api_mgr_" + SUFFIX,
                "temporaryPassword", "Admin@1234",
                "role", "MANAGER"
        );

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/admin/users"),
                HttpMethod.POST,
                new HttpEntity<>(body, bearerHeaders(adminToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> created = data(resp);
        assertThat(created.get("username")).isEqualTo("api_mgr_" + SUFFIX);
        assertThat(created.get("role")).isEqualTo("MANAGER");

        // Clean up this API-created user after assertion
        Integer createdId = (Integer) created.get("id");
        jdbc.update("DELETE FROM user_roles WHERE user_id = ?", createdId);
        jdbc.update("DELETE FROM resource_profiles WHERE user_id = ?", createdId);
        jdbc.update("DELETE FROM users WHERE id = ?", createdId);
    }

    // ── T3: Admin creates employee user via API ────────────────────────────

    @Test
    @Order(3)
    @DisplayName("T3 — Admin creates a new Employee user via the API")
    void adminCreatesEmployeeUser() {
        assertThat(adminToken).as("adminToken must be set by T1").isNotBlank();

        Map<String, Object> body = Map.of(
                "fullName", "API Employee " + SUFFIX,
                "email", "apiemp" + SUFFIX + "@prm.test",
                "username", "api_emp_" + SUFFIX,
                "temporaryPassword", "Admin@1234",
                "role", "EMPLOYEE"
        );

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/admin/users"),
                HttpMethod.POST,
                new HttpEntity<>(body, bearerHeaders(adminToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> created = data(resp);
        assertThat(created.get("role")).isEqualTo("EMPLOYEE");
        assertThat((Boolean) created.get("forcePasswordChange")).isTrue();

        // Clean up
        Integer createdId = (Integer) created.get("id");
        jdbc.update("DELETE FROM user_roles WHERE user_id = ?", createdId);
        jdbc.update("DELETE FROM resource_profiles WHERE user_id = ?", createdId);
        jdbc.update("DELETE FROM users WHERE id = ?", createdId);
    }

    // ── T4: Admin creates project via API ──────────────────────────────────

    @Test
    @Order(4)
    @DisplayName("T4 — Admin creates a project via the API")
    void adminCreatesProject() {
        assertThat(adminToken).as("adminToken must be set by T1").isNotBlank();

        Map<String, Object> body = Map.of(
                "name", "API Project " + SUFFIX,
                "description", "Created via admin API in E2E test",
                "startDate", "2026-01-01",
                "endDate", "2026-12-31",
                "status", "ACTIVE",
                "managerId", testManagerUserId,
                "totalStoryPoints", 80
        );

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/admin/projects"),
                HttpMethod.POST,
                new HttpEntity<>(body, bearerHeaders(adminToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> created = data(resp);
        assertThat(created.get("name")).isEqualTo("API Project " + SUFFIX);
        assertThat(created.get("status")).isEqualTo("ACTIVE");

        // Clean up this separately created project
        Integer createdProjectId = (Integer) created.get("projectId");
        jdbc.update("DELETE FROM projects WHERE id = ?", createdProjectId);
    }

    // ── T5: Manager login ──────────────────────────────────────────────────

    @Test
    @Order(5)
    @DisplayName("T5 — Manager can log in")
    void managerLogin() {
        ResponseEntity<Map> resp = rest.postForEntity(
                url("/api/auth/login"),
                Map.of("username", "t_mgr_" + SUFFIX, "password", PW_PLAIN),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = data(resp);
        assertThat(body.get("role")).isEqualTo("MANAGER");
        managerToken = (String) body.get("token");
    }

    // ── T6: Manager views dashboard ────────────────────────────────────────

    @Test
    @Order(6)
    @DisplayName("T6 — Manager dashboard returns the test employee in team")
    @SuppressWarnings("unchecked")
    void managerViewsDashboard() {
        assertThat(managerToken).as("managerToken must be set by T5").isNotBlank();

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/manager/dashboard"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(managerToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = data(resp);
        List<Map<String, Object>> bench = (List<Map<String, Object>>) body.get("benchEmployees");
        assertThat(bench).isNotNull();

        boolean found = bench.stream()
                .anyMatch(e -> String.valueOf(testEmployeeProfileId).equals(String.valueOf(e.get("employeeId"))));
        assertThat(found).as("Test employee should appear on manager's bench").isTrue();
    }

    // ── T7: Manager allocates employee ─────────────────────────────────────

    @Test
    @Order(7)
    @DisplayName("T7 — Manager allocates test employee to test project at 60%")
    void managerAllocatesEmployee() {
        assertThat(managerToken).isNotBlank();

        Map<String, Object> body = Map.of(
                "employeeId", testEmployeeProfileId,
                "projectId", testProjectId,
                "utilisationPercentage", 60,
                "fromDate", "2026-06-01",
                "toDate", "2026-12-31"
        );

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/manager/allocations"),
                HttpMethod.POST,
                new HttpEntity<>(body, bearerHeaders(managerToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> created = data(resp);
        assertThat(created.get("utilisationPercentage")).isEqualTo(60);
        testAllocationId = (Integer) created.get("allocationId");
    }

    // ── T8: Employee login ─────────────────────────────────────────────────

    @Test
    @Order(8)
    @DisplayName("T8 — Employee can log in")
    void employeeLogin() {
        ResponseEntity<Map> resp = rest.postForEntity(
                url("/api/auth/login"),
                Map.of("username", "t_emp_" + SUFFIX, "password", PW_PLAIN),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = data(resp);
        assertThat(body.get("role")).isEqualTo("EMPLOYEE");
        employeeToken = (String) body.get("token");
    }

    // ── T9: Employee views allocations ─────────────────────────────────────

    @Test
    @Order(9)
    @DisplayName("T9 — Employee sees the allocation created by the manager")
    @SuppressWarnings("unchecked")
    void employeeViewsAllocations() {
        assertThat(employeeToken).isNotBlank();

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/employee/allocations"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(employeeToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Map<String, Object>> allocations = dataList(resp);
        assertThat(allocations).isNotEmpty();
        boolean found = allocations.stream()
                .anyMatch(a -> String.valueOf(testProjectId).equals(String.valueOf(a.get("projectId"))));
        assertThat(found).as("Allocation to test project should be visible to employee").isTrue();
    }

    // ── T10: Employee submits timesheet ────────────────────────────────────

    @Test
    @Order(10)
    @DisplayName("T10 — Employee submits a weekly timesheet")
    void employeeSubmitsTimesheet() {
        assertThat(employeeToken).isNotBlank();

        // Use Monday of current week
        LocalDate monday = LocalDate.of(2026, 6, 1); // within allocation range

        Map<String, Object> entry = Map.of(
                "projectId", testProjectId,
                "hoursLogged", 24,
                "activityTags", List.of("Java", "Spring Boot", "REST API")
        );

        Map<String, Object> body = Map.of(
                "weekStart", monday.toString(),
                "entries", List.of(entry)
        );

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/employee/timesheets"),
                HttpMethod.POST,
                new HttpEntity<>(body, bearerHeaders(employeeToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> created = data(resp);
        assertThat(created.get("status")).isEqualTo("SUBMITTED");
        assertThat(created.get("totalHours")).isEqualTo(24);
    }

    // ── T11: Manager views team timesheets ─────────────────────────────────

    @Test
    @Order(11)
    @DisplayName("T11 — Manager can see the employee's submitted timesheet")
    @SuppressWarnings("unchecked")
    void managerViewsTeamTimesheets() {
        assertThat(managerToken).isNotBlank();

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/manager/timesheets?weekStart=2026-06-01"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(managerToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Map<String, Object>> entries = dataList(resp);
        boolean found = entries.stream()
                .anyMatch(e -> "SUBMITTED".equals(e.get("status")) &&
                        String.valueOf(testEmployeeProfileId).equals(String.valueOf(e.get("employeeId"))));
        assertThat(found).as("Manager should see the employee's submitted timesheet").isTrue();
    }

    // ── T12: Over-allocation is rejected ──────────────────────────────────

    @Test
    @Order(12)
    @DisplayName("T12 — Second allocation is rejected because it would exceed 100%")
    void overAllocationIsRejected() {
        assertThat(managerToken).isNotBlank();

        // Employee is already at 60%; try to add another 50% → 110% — must fail
        Map<String, Object> body = Map.of(
                "employeeId", testEmployeeProfileId,
                "projectId", testProjectId,
                "utilisationPercentage", 50,
                "fromDate", "2026-06-01",
                "toDate", "2026-12-31"
        );

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/manager/allocations"),
                HttpMethod.POST,
                new HttpEntity<>(body, bearerHeaders(managerToken)),
                Map.class);

        assertThat(resp.getStatusCode().is4xxClientError()).isTrue();
        assertThat((Boolean) resp.getBody().get("success")).isFalse();
        assertThat((String) resp.getBody().get("errorCode")).isEqualTo("UTILISATION_EXCEEDED");
    }

    // ── T13: Auth enforcement — wrong role gets 403 ────────────────────────

    @Test
    @Order(13)
    @DisplayName("T13 — Employee calling a Manager API receives 403 Forbidden")
    void employeeCannotCallManagerApi() {
        assertThat(employeeToken).isNotBlank();

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/manager/dashboard"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(employeeToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ── T14: Unauthenticated call is rejected ──────────────────────────────

    @Test
    @Order(14)
    @DisplayName("T14 — Unauthenticated request to a protected endpoint is rejected")
    void unauthenticatedCallIsRejected() {
        ResponseEntity<Map> resp = rest.getForEntity(
                url("/api/manager/dashboard"),
                Map.class);

        assertThat(resp.getStatusCode().value()).isIn(401, 403);
    }

    // ── T15: Manager views project detail ──────────────────────────────────

    @Test
    @Order(15)
    @DisplayName("T15 — Manager can view project detail with milestones and allocations")
    @SuppressWarnings("unchecked")
    void managerViewsProjectDetail() {
        assertThat(managerToken).isNotBlank();

        ResponseEntity<Map> resp = rest.exchange(
                url("/api/manager/projects/" + testProjectId),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(managerToken)),
                Map.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> detail = data(resp);
        assertThat(detail.get("name")).isEqualTo("E2E Project " + SUFFIX);

        List<Map<String, Object>> milestones = (List<Map<String, Object>>) detail.get("milestones");
        assertThat(milestones).isNotEmpty();

        List<Map<String, Object>> allocations = (List<Map<String, Object>>) detail.get("allocations");
        assertThat(allocations).isNotEmpty();
        assertThat(allocations.get(0).get("utilisationPercentage")).isEqualTo(60);
    }

    // ── T16: Wrong login credentials ────────────────────────────────────────

    @Test
    @Order(16)
    @DisplayName("T16 — Login with wrong password is rejected")
    void wrongPasswordIsRejected() {
        ResponseEntity<Map> resp = rest.postForEntity(
                url("/api/auth/login"),
                Map.of("username", "t_adm_" + SUFFIX, "password", "WrongPass99"),
                Map.class);

        assertThat(resp.getStatusCode().is4xxClientError()).isTrue();
        assertThat((Boolean) resp.getBody().get("success")).isFalse();
    }
}
