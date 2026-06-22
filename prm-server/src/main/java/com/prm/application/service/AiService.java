package com.prm.application.service;

import com.prm.application.dto.TeamBuildRequest;
import com.prm.application.dto.TeamRoleRequest;
import com.prm.domain.exception.LlmException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Resource;
import com.prm.domain.model.UserSkill;
import com.prm.domain.model.enums.ResourceStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.ResourceRepository;
import com.prm.domain.repository.UserSkillRepository;

import java.util.Comparator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Orchestrates AI-powered features for the Manager role.
 *
 * <p>Builds structured prompts from live domain data (company-wide resource pool,
 * skills, project health, timesheets) and delegates text generation to the
 * injected {@link LlmService}. The rest of the application never touches
 * the LLM directly — swap providers by replacing the {@link LlmService} bean.
 *
 * <p>Two capabilities are exposed:
 * <ol>
 *   <li><b>Skill Match</b> — given a plain-English requirement and the
 *       <em>entire company resource pool</em> (all bench employees plus any
 *       allocated employee with spare bandwidth, across all managers), returns
 *       ranked suggestions with reasons.</li>
 *   <li><b>Risk Summary</b> — given a project's milestone status, overdue
 *       flags, allocation data, and risk flags, returns a plain-English
 *       paragraph that the manager can act on.</li>
 * </ol>
 */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    static final String SKILL_MATCH_FALLBACK =
            "AI suggestions are temporarily unavailable. " +
            "Please use the Resource Dashboard to browse bench employees manually.";

    static final String RISK_SUMMARY_FALLBACK =
            "AI risk analysis is temporarily unavailable. " +
            "Please review the milestone status and risk flags listed above manually.";

    static final String TEAM_BUILD_FALLBACK =
            "AI Team Builder is temporarily unavailable. " +
            "Please use the Resource Dashboard to browse available employees manually.";

    private final LlmService llmService;
    private final ManagerProjectService projectService;
    private final ResourceRepository employeeRepository;
    private final UserSkillRepository employeeSkillRepository;
    private final AllocationRepository allocationRepository;

    public AiService(LlmService llmService,
                     ManagerProjectService projectService,
                     ResourceRepository employeeRepository,
                     UserSkillRepository employeeSkillRepository,
                     AllocationRepository allocationRepository) {
        this.llmService = llmService;
        this.projectService = projectService;
        this.employeeRepository = employeeRepository;
        this.employeeSkillRepository = employeeSkillRepository;
        this.allocationRepository = allocationRepository;
    }

    // ── Skill Match ────────────────────────────────────────────────

    /**
     * Return AI-generated skill-match suggestions for a natural language query.
     * Searches the <em>entire company resource pool</em> — all bench employees
     * and all allocated employees with spare bandwidth (utilisation &lt; 100%),
     * regardless of which manager they report to.
     *
     * @param managerUserId the authenticated manager's user ID (used for project context only)
     * @param query         plain-English description of the resource requirement
     * @param projectId     optional — the project being staffed; adds project
     *                      name/status to the prompt for better context
     * @return formatted multi-line string with ranked suggestions and reasons
     */
    public String skillMatch(Integer managerUserId, String query, Integer projectId) {
        String resourceContext = buildGlobalResourceContext();

        // Optionally enrich with project context (BRD Screen 4.2 Step 1)
        String projectContext = resolveProjectContext(projectId, managerUserId);

        String prompt = buildSkillMatchPrompt(query, resourceContext, projectContext);
        try {
            return llmService.generateContent(prompt);
        } catch (LlmException e) {
            log.warn("Skill-match LLM call failed, returning fallback message. Reason: {}", e.getMessage());
            return SKILL_MATCH_FALLBACK;
        }
    }

    /**
     * Build a context string covering ALL available resources company-wide:
     * <ul>
     *   <li>Every BENCH employee (fully available, 0 % utilisation)</li>
     *   <li>Every ALLOCATED employee whose current utilisation is &lt; 100 %
     *       (i.e. they still have bandwidth to take on more work)</li>
     * </ul>
     * Each entry includes the employee's reporting manager so the requesting
     * manager knows who to coordinate with for cross-team assignments.
     */
    private String buildGlobalResourceContext() {
        LocalDate today = LocalDate.now();

        // Cache of managerId → manager full name to avoid repeated DB lookups
        Map<Integer, String> managerNameCache = new HashMap<>();

        List<Resource> benchEmployees = employeeRepository.findByStatus(ResourceStatus.BENCH);
        List<Resource> allocatedEmployees = employeeRepository.findByStatus(ResourceStatus.ALLOCATED);

        StringBuilder context = new StringBuilder();

        context.append("BENCH (fully available — 0% utilisation):\n");
        for (Resource emp : benchEmployees) {
            List<String> skills = skillNames(emp.getUserId());
            String managerName = resolveManagerName(emp.getManagerId(), managerNameCache);
            context.append(String.format("  - %s (ID:%d, dept:%s, designation:%s, manager:%s, util:0%%, skills:%s)%n",
                    emp.getFullName(),
                    emp.getUserId(),
                    nullSafe(emp.getDepartment()),
                    nullSafe(emp.getDesignation()),
                    managerName,
                    skills.isEmpty() ? "none" : String.join(", ", skills)));
        }

        context.append("WITH BANDWIDTH (allocated but utilisation < 100%):\n");
        for (Resource emp : allocatedEmployees) {
            int utilisation = allocationRepository.calculateOverlappingUtilisation(
                    emp.getUserId(), today, today);
            if (utilisation < 100) {
                String managerName = resolveManagerName(emp.getManagerId(), managerNameCache);
                context.append(String.format("  - %s (ID:%d, dept:%s, designation:%s, manager:%s, util:%d%%)%n",
                        emp.getFullName(),
                        emp.getUserId(),
                        nullSafe(emp.getDepartment()),
                        nullSafe(emp.getDesignation()),
                        managerName,
                        utilisation));
            }
        }

        return context.toString();
    }

    /**
     * Look up the manager's full name by their user ID.
     * Uses a local cache to avoid redundant DB lookups when several employees
     * share the same manager.
     */
    private String resolveManagerName(Integer managerId, Map<Integer, String> cache) {
        if (managerId == null) {
            return "-";
        }
        return cache.computeIfAbsent(managerId, id ->
                employeeRepository.findById(id)
                        .map(Resource::getFullName)
                        .orElse("Manager #" + id));
    }

    /**
     * Fetch project name and status for prompt context.
     * Returns an empty string when projectId is null or not accessible.
     */
    private String resolveProjectContext(Integer projectId, Integer managerUserId) {
        if (projectId == null) {
            return "";
        }
        try {
            var detail = projectService.getProjectDetail(projectId, managerUserId);
            return String.format("Project being staffed: %s (ID:%d, status:%s)%n",
                    detail.getName(), detail.getProjectId(), nullSafe(detail.getStatus()));
        } catch (Exception e) {
            // Project not found or not owned by this manager — proceed without context
            return "";
        }
    }

    // ── Team Builder ───────────────────────────────────────────────

    /**
     * Single-pass AI team staffing: given a list of roles (each with required skills
     * and an optional proficiency level), find the best available employee for every
     * role in one shot. No employee is ever assigned to two roles.
     *
     * <p>The prompt includes three tiers of employees:
     * <ol>
     *   <li>BENCH — fully available (0 % utilisation)</li>
     *   <li>WITH BANDWIDTH — allocated but utilisation &lt; 100 %</li>
     *   <li>FULLY OCCUPIED — for gap analysis only; the AI uses these to explain
     *       <em>why</em> a role cannot be filled (skill exists but person is busy
     *       until a given date).</li>
     * </ol>
     *
     * @param managerUserId authenticated manager's user ID (for optional project context)
     * @param request       the roles and optional project ID
     * @return formatted multi-line string with per-role assignment or gap explanation
     *         plus a summary line; returns a static fallback if all LLM providers fail
     */
    public String buildTeam(Integer managerUserId, TeamBuildRequest request) {
        LocalDate today = LocalDate.now();
        Map<Integer, String> managerNameCache = new HashMap<>();

        // ── Available pool ─────────────────────────────────────────
        List<Resource> benchEmployees     = employeeRepository.findByStatus(ResourceStatus.BENCH);
        List<Resource> allocatedEmployees = employeeRepository.findByStatus(ResourceStatus.ALLOCATED);

        StringBuilder availableContext = new StringBuilder();
        availableContext.append("BENCH (fully available — 0% utilisation):\n");
        for (Resource emp : benchEmployees) {
            List<String> skills = skillNames(emp.getUserId());
            availableContext.append(String.format(
                    "  - %s (ID:%d, dept:%s, designation:%s, manager:%s, skills:%s)%n",
                    emp.getFullName(), emp.getUserId(),
                    nullSafe(emp.getDepartment()), nullSafe(emp.getDesignation()),
                    resolveManagerName(emp.getManagerId(), managerNameCache),
                    skills.isEmpty() ? "none" : String.join(", ", skills)));
        }

        availableContext.append("WITH BANDWIDTH (allocated, utilisation < 100%):\n");
        for (Resource emp : allocatedEmployees) {
            int util = allocationRepository.calculateOverlappingUtilisation(
                    emp.getUserId(), today, today);
            if (util < 100) {
                availableContext.append(String.format(
                        "  - %s (ID:%d, dept:%s, designation:%s, manager:%s, util:%d%%)%n",
                        emp.getFullName(), emp.getUserId(),
                        nullSafe(emp.getDepartment()), nullSafe(emp.getDesignation()),
                        resolveManagerName(emp.getManagerId(), managerNameCache), util));
            }
        }

        // ── Fully-occupied pool (gap analysis) ─────────────────────
        StringBuilder occupiedContext = new StringBuilder();
        occupiedContext.append("FULLY OCCUPIED (cannot be assigned — include only in gap analysis):\n");
        for (Resource emp : allocatedEmployees) {
            int util = allocationRepository.calculateOverlappingUtilisation(
                    emp.getUserId(), today, today);
            if (util >= 100) {
                // Find the latest toDate across this employee's active allocations
                // so we can tell the manager when the person will next be free.
                LocalDate freeFrom = allocationRepository.findActiveByUserId(emp.getUserId())
                        .stream()
                        .map(Allocation::getToDate)
                        .filter(d -> d != null)
                        .max(Comparator.naturalOrder())
                        .orElse(null);
                List<String> skills = skillNames(emp.getUserId());
                occupiedContext.append(String.format(
                        "  - %s (ID:%d, dept:%s, designation:%s, skills:%s, free from:%s)%n",
                        emp.getFullName(), emp.getUserId(),
                        nullSafe(emp.getDepartment()), nullSafe(emp.getDesignation()),
                        skills.isEmpty() ? "none" : String.join(", ", skills),
                        freeFrom != null ? freeFrom.toString() : "unknown"));
            }
        }

        String projectContext = resolveProjectContext(request.getProjectId(), managerUserId);
        String prompt = buildTeamPrompt(request.getRoles(), availableContext.toString(),
                occupiedContext.toString(), projectContext);
        try {
            return llmService.generateContent(prompt);
        } catch (LlmException e) {
            log.warn("Team-builder LLM call failed, returning fallback message. Reason: {}", e.getMessage());
            return TEAM_BUILD_FALLBACK;
        }
    }

    // ── Risk Summary ───────────────────────────────────────────────

    /**
     * Return an AI-generated plain-English risk summary for a project.
     *
     * @param managerUserId authenticated manager's user ID
     * @param projectId     project to analyse
     * @return formatted multi-line risk summary paragraph
     */
    public String riskSummary(Integer managerUserId, Integer projectId) {
        var detail = projectService.getProjectDetail(projectId, managerUserId);

        StringBuilder projectContext = new StringBuilder();
        projectContext.append(String.format("Project: %s (ID:%d)%n", detail.getName(), detail.getProjectId()));
        projectContext.append(String.format("Status: %s | Health: %s%n",
                detail.getStatus(), nullSafe(detail.getHealth())));
        projectContext.append(String.format("Story Points: %d done / %d total%n",
                detail.getSpDone(), detail.getTotalStoryPoints()));

        if (detail.getRiskFlags() != null && !detail.getRiskFlags().isEmpty()) {
            projectContext.append("Risk Flags:\n");
            for (String flag : detail.getRiskFlags()) {
                projectContext.append("  - ").append(flag).append("\n");
            }
        }

        if (detail.getMilestones() != null) {
            projectContext.append("Milestones:\n");
            for (var m : detail.getMilestones()) {
                String overdueTag = Boolean.TRUE.equals(m.isOverdue()) ? " [OVERDUE]" : "";
                projectContext.append(String.format("  - %s | %s | due:%s | %dsp%s%n",
                        m.getTitle(), m.getStatus(), nullSafe(m.getDueDate()), m.getStoryPoints(), overdueTag));
            }
        }

        if (detail.getAllocations() != null) {
            projectContext.append("Current Allocations:\n");
            for (var a : detail.getAllocations()) {
                projectContext.append(String.format("  - %s (%d%%)%n",
                        a.getEmployeeName(), a.getUtilisationPercentage()));
            }
        }

        String prompt = buildRiskSummaryPrompt(projectContext.toString());
        try {
            return llmService.generateContent(prompt);
        } catch (LlmException e) {
            log.warn("Risk-summary LLM call failed, returning fallback message. Reason: {}", e.getMessage());
            return RISK_SUMMARY_FALLBACK;
        }
    }

    // ── Prompt Templates ───────────────────────────────────────────

    private String buildSkillMatchPrompt(String requirement, String resourceContext, String projectContext) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are a resource planning assistant for a software company.\n\n");
        if (!projectContext.isEmpty()) {
            prompt.append(projectContext).append("\n");
        }
        prompt.append("A manager has described a resource requirement:\n")
              .append("\"").append(requirement).append("\"\n\n")
              .append("Below is the company-wide pool of available resources ")
              .append("(bench employees and allocated employees with spare bandwidth, ")
              .append("across ALL managers in the organisation):\n")
              .append(resourceContext).append("\n")
              .append("Based on the requirement")
              .append(projectContext.isEmpty() ? "" : " and the project being staffed")
              .append(", suggest the TOP 3 best matching employees from the pool above. ")
              .append("For each suggestion provide: employee name, ID, their current manager, ")
              .append("a one-sentence reason why they are a good fit, ")
              .append("and any availability concern. ")
              .append("If the employee is under a different manager, note that coordination ")
              .append("with that manager will be required before allocation.\n")
              .append("Format each result as:\n")
              .append("#N  [Name] (ID: X)\n")
              .append("    Manager: ...\n")
              .append("    Reason: ...\n")
              .append("    Availability: ...\n\n")
              .append("Only suggest employees from the pool. Do not invent people. ")
              .append("If no one is a good match, say so clearly.");
        return prompt.toString();
    }

    private String buildRiskSummaryPrompt(String projectContext) {
        return "You are a project health analyst for a software delivery company.\n\n"
                + "Here is the current state of a project:\n"
                + projectContext + "\n"
                + "Write a concise, plain-English risk summary (3-5 sentences) that a delivery manager "
                + "can immediately act on. Highlight the most critical risks, mention any overdue milestones, "
                + "and suggest one concrete next action. "
                + "Do not use bullet points — write as a coherent paragraph. "
                + "Be direct and specific.";
    }
    private String buildTeamPrompt(List<TeamRoleRequest> roles,
                                   String availableContext,
                                   String occupiedContext,
                                   String projectContext) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are a resource planning assistant for a software company.\n\n");

        if (!projectContext.isEmpty()) {
            prompt.append(projectContext).append("\n");
        }

        prompt.append("A manager needs to staff a team. Here are the roles to fill:\n\n");
        int roleNum = 1;
        for (TeamRoleRequest role : roles) {
            prompt.append(String.format("Role %d: %s%n", roleNum++, role.getRoleName()));
            prompt.append(String.format("  Required skills : %s%n",
                    String.join(", ", role.getRequiredSkills())));
            if (role.getProficiency() != null && !role.getProficiency().isBlank()) {
                prompt.append(String.format("  Proficiency     : %s%n", role.getProficiency()));
            }
        }

        prompt.append("\n");
        prompt.append(availableContext).append("\n");
        prompt.append(occupiedContext).append("\n");

        prompt.append("""
                INSTRUCTIONS:
                1. Assign the single best available employee (BENCH or WITH BANDWIDTH) to each role.
                2. Never assign the same person to two roles.
                3. Prefer BENCH employees over those with bandwidth.
                4. For each role that CANNOT be filled from the available pool:
                   a. If someone in FULLY OCCUPIED has the required skill(s), report:
                      UNASSIGNED: [Name] has the skills but is fully occupied until [free-from date].
                   b. If nobody in the entire pool (available OR occupied) has the required skill(s), report:
                      UNASSIGNED: No employee in the resource pool has [missing skill(s)]. Consider hiring or training.
                5. Be specific — name the exact missing skill or the occupied person.

                FORMAT — output exactly this structure for each role:
                ROLE: [Role Name]
                  ASSIGNED  : [Name] (ID: X, manager: Y) | [one-sentence reason]
                  -or-
                  UNASSIGNED: [plain-English reason]

                After all roles, append:
                SUMMARY:
                  [X] of [total] roles filled.
                  [One sentence of actionable advice if any roles are unfilled, otherwise \"Team is fully staffed.\"]
                """);

        prompt.append("\nOnly use people listed above. Do not invent employees.");
        return prompt.toString();
    }

    /** Convenience method to get skill names for an employee. */
    private List<String> skillNames(Integer userId) {
        return employeeSkillRepository.findByUserId(userId)
                .stream().map(UserSkill::getSkillName).collect(Collectors.toList());
    }
    private String nullSafe(Object value) {
        return value != null ? value.toString() : "-";
    }
}
