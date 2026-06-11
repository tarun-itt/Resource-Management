package com.prm.application.service;

import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.SystemConfiguration;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Orchestrates AI-powered features for the Manager role.
 *
 * <p>Builds structured prompts from live domain data (team roster, skills,
 * project health, timesheets) and delegates text generation to the
 * injected {@link LlmService}. The rest of the application never touches
 * the LLM directly — swap providers by replacing the {@link LlmService} bean.
 *
 * <p>Two capabilities are exposed:
 * <ol>
 *   <li><b>Skill Match</b> — given a plain-English requirement and the
 *       manager's team roster (names, skills, utilisation, recent activity),
 *       returns ranked suggestions with reasons.</li>
 *   <li><b>Risk Summary</b> — given a project's milestone status, overdue
 *       flags, allocation data, and risk flags, returns a plain-English
 *       paragraph that the manager can act on.</li>
 * </ol>
 */
@Service
public class AiService {

    private final LlmService llmService;
    private final ManagerDashboardService dashboardService;
    private final ManagerProjectService projectService;

    public AiService(LlmService llmService,
                     ManagerDashboardService dashboardService,
                     ManagerProjectService projectService) {
        this.llmService = llmService;
        this.dashboardService = dashboardService;
        this.projectService = projectService;
    }

    // ── Skill Match ────────────────────────────────────────────────

    /**
     * Return AI-generated skill-match suggestions for a natural language query.
     *
     * @param managerUserId the authenticated manager's user ID (scoping)
     * @param query         plain-English description of the resource requirement
     * @param projectId     optional — the project being staffed; adds project
     *                      name/status to the prompt for better context
     * @return formatted multi-line string with ranked suggestions and reasons
     */
    public String skillMatch(Integer managerUserId, String query, Integer projectId) {
        // Fetch team data to include in the prompt
        var dashboard = dashboardService.buildDashboard(managerUserId);

        StringBuilder teamContext = new StringBuilder();
        teamContext.append("BENCH (fully or partially available):\n");
        if (dashboard.getBenchEmployees() != null) {
            for (var emp : dashboard.getBenchEmployees()) {
                teamContext.append(String.format("  - %s (ID:%d, dept:%s, util:0%%, skills:%s)%n",
                        emp.getName(),
                        emp.getEmployeeId(),
                        nullSafe(emp.getDepartment()),
                        emp.getSkills() != null ? String.join(", ", emp.getSkills()) : "none"));
            }
        }
        teamContext.append("ACTIVE (partially or fully allocated):\n");
        if (dashboard.getActiveEmployees() != null) {
            for (var emp : dashboard.getActiveEmployees()) {
                teamContext.append(String.format("  - %s (ID:%d, dept:%s, util:%d%%)%n",
                        emp.getName(),
                        emp.getEmployeeId(),
                        nullSafe(emp.getDepartment()),
                        emp.getCurrentUtilisation()));
            }
        }

        // Optionally enrich with project context (BRD Screen 4.2 Step 1)
        String projectContext = resolveProjectContext(projectId, managerUserId);

        String prompt = buildSkillMatchPrompt(query, teamContext.toString(), projectContext);
        return llmService.generateContent(prompt);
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
        return llmService.generateContent(prompt);
    }

    // ── Prompt Templates ───────────────────────────────────────────

    private String buildSkillMatchPrompt(String requirement, String teamContext, String projectContext) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are a resource planning assistant for a software company.\n\n");
        if (!projectContext.isEmpty()) {
            prompt.append(projectContext).append("\n");
        }
        prompt.append("A manager has described a resource requirement:\n")
              .append("\"").append(requirement).append("\"\n\n")
              .append("Here is the current team roster:\n")
              .append(teamContext).append("\n")
              .append("Based on the requirement")
              .append(projectContext.isEmpty() ? "" : " and the project being staffed")
              .append(", suggest the TOP 3 best matching employees from the roster above. ")
              .append("For each suggestion provide: employee name, ID, a one-sentence reason why they are a good fit, ")
              .append("and any availability concern. ")
              .append("Format each result as:\n")
              .append("#N  [Name] (ID: X)\n")
              .append("    Reason: ...\n")
              .append("    Availability: ...\n\n")
              .append("Only suggest employees from the roster. Do not invent people. ")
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

    private String nullSafe(Object value) {
        return value != null ? value.toString() : "-";
    }
}
