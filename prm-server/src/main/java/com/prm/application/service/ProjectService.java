package com.prm.application.service;

import com.prm.application.dto.CreateMilestoneRequest;
import com.prm.application.dto.CreateProjectRequest;
import com.prm.application.dto.ProjectResponse;
import com.prm.application.dto.UpdateMilestoneRequest;
import com.prm.application.dto.UpdateProjectRequest;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Milestone;
import com.prm.domain.model.Project;
import com.prm.domain.model.User;
import com.prm.domain.model.enums.MilestoneStatus;
import com.prm.domain.model.enums.ProjectHealth;
import com.prm.domain.model.enums.ProjectStatus;
import com.prm.domain.model.enums.UserRole;
import com.prm.domain.repository.MilestoneRepository;
import com.prm.domain.repository.ProjectRepository;
import com.prm.domain.repository.UserRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Business logic for project and milestone management (Admin role).
 * Covers Screens 3.2.1 — 3.2.4 from the BRD.
 */
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final MilestoneRepository milestoneRepository;
    private final UserRepository userRepository;

    public ProjectService(ProjectRepository projectRepository,
                          MilestoneRepository milestoneRepository,
                          UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.milestoneRepository = milestoneRepository;
        this.userRepository = userRepository;
    }

    // ── Project CRUD ─────────────────────────────────────────────────

    /**
     * Screen 3.2.1 — Create a new project.
     */
    public ProjectResponse createProject(CreateProjectRequest request) {
        // Validate dates
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BusinessRuleViolationException("INVALID_DATES",
                    "End date must be on or after start date");
        }

        // Validate manager if provided
        if (request.getManagerId() != null) {
            validateManagerExists(request.getManagerId());
        }

        ProjectStatus status = parseProjectStatus(request.getStatus(), ProjectStatus.PLANNED);

        Project project = new Project();
        project.setName(request.getName());
        project.setDescription(request.getDescription());
        project.setStartDate(request.getStartDate());
        project.setEndDate(request.getEndDate());
        project.setStatus(status);
        project.setHealth(ProjectHealth.ON_TRACK);
        project.setManagerId(request.getManagerId());
        project.setTotalStoryPoints(request.getTotalStoryPoints());

        Project saved = projectRepository.save(project);
        List<Milestone> milestones = milestoneRepository.findByProjectId(saved.getProjectId());
        return buildProjectResponse(saved, milestones);
    }

    /**
     * Screen 3.2.2 — List all projects with SP Done/Total computed.
     */
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(project -> {
                    List<Milestone> milestones = milestoneRepository.findByProjectId(project.getProjectId());
                    return buildProjectResponse(project, milestones);
                })
                .collect(Collectors.toList());
    }

    /**
     * Get a single project with its milestones.
     */
    public ProjectResponse getProjectById(Integer projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", String.valueOf(projectId)));
        List<Milestone> milestones = milestoneRepository.findByProjectId(projectId);
        return buildProjectResponse(project, milestones);
    }

    /**
     * Screen 3.2.3 — Update project details.
     * Only non-null fields are applied.
     */
    public ProjectResponse updateProject(Integer projectId, UpdateProjectRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", String.valueOf(projectId)));

        if (request.getName() != null && !request.getName().isBlank()) {
            project.setName(request.getName());
        }
        if (request.getDescription() != null) {
            project.setDescription(request.getDescription());
        }
        if (request.getStartDate() != null) {
            project.setStartDate(request.getStartDate());
        }
        if (request.getEndDate() != null) {
            project.setEndDate(request.getEndDate());
        }
        if (request.getStatus() != null) {
            project.setStatus(parseProjectStatus(request.getStatus(), project.getStatus()));
        }
        if (request.getManagerId() != null) {
            validateManagerExists(request.getManagerId());
            project.setManagerId(request.getManagerId());
        }
        if (request.getTotalStoryPoints() != null) {
            project.setTotalStoryPoints(request.getTotalStoryPoints());
        }

        // Validate dates after applying
        if (project.getEndDate().isBefore(project.getStartDate())) {
            throw new BusinessRuleViolationException("INVALID_DATES",
                    "End date must be on or after start date");
        }

        Project updated = projectRepository.save(project);
        List<Milestone> milestones = milestoneRepository.findByProjectId(projectId);
        return buildProjectResponse(updated, milestones);
    }

    // ── Milestone Management ─────────────────────────────────────────

    /**
     * Screen 3.2.4 — List milestones for a project.
     */
    public List<Milestone> getMilestones(Integer projectId) {
        // Validate project exists
        projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", String.valueOf(projectId)));
        return milestoneRepository.findByProjectId(projectId);
    }

    /**
     * Screen 3.2.4 — Add a milestone to a project.
     */
    public Milestone addMilestone(Integer projectId, CreateMilestoneRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", String.valueOf(projectId)));

        if (request.getDueDate().isBefore(project.getStartDate())) {
            throw new BusinessRuleViolationException("INVALID_MILESTONE_DATE",
                    "Milestone due date cannot be before the project start date");
        }

        Milestone milestone = new Milestone();
        milestone.setProjectId(projectId);
        milestone.setTitle(request.getTitle());
        milestone.setDueDate(request.getDueDate());
        milestone.setStoryPoints(request.getStoryPoints());
        milestone.setStatus(MilestoneStatus.NOT_STARTED);

        return milestoneRepository.save(milestone);
    }

    /**
     * Screen 3.2.4 — Update a milestone (title, due date, story points, or status).
     */
    public Milestone updateMilestone(Integer projectId, Integer milestoneId,
                                     UpdateMilestoneRequest request) {
        // Validate project exists
        projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", String.valueOf(projectId)));

        Milestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone", String.valueOf(milestoneId)));

        if (!milestone.getProjectId().equals(projectId)) {
            throw new BusinessRuleViolationException("MILESTONE_PROJECT_MISMATCH",
                    "Milestone does not belong to the specified project");
        }

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            milestone.setTitle(request.getTitle());
        }
        if (request.getDueDate() != null) {
            milestone.setDueDate(request.getDueDate());
        }
        if (request.getStoryPoints() != null) {
            milestone.setStoryPoints(request.getStoryPoints());
        }
        if (request.getStatus() != null) {
            milestone.setStatus(parseMilestoneStatus(request.getStatus()));
        }

        return milestoneRepository.save(milestone);
    }

    /**
     * Delete a milestone from a project.
     */
    public void deleteMilestone(Integer projectId, Integer milestoneId) {
        // Validate project exists
        projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", String.valueOf(projectId)));

        Milestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone", String.valueOf(milestoneId)));

        if (!milestone.getProjectId().equals(projectId)) {
            throw new BusinessRuleViolationException("MILESTONE_PROJECT_MISMATCH",
                    "Milestone does not belong to the specified project");
        }

        milestoneRepository.softDeleteById(milestoneId);
    }

    // ── Private Helpers ──────────────────────────────────────────────

    private void validateManagerExists(Integer managerId) {
        User manager = userRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", String.valueOf(managerId)));
        if (manager.getRole() != UserRole.MANAGER) {
            throw new BusinessRuleViolationException("INVALID_MANAGER_ROLE",
                    "The selected user does not have the MANAGER role");
        }
    }

    private ProjectResponse buildProjectResponse(Project project, List<Milestone> milestones) {
        int spDone = milestones.stream()
                .filter(m -> MilestoneStatus.DONE == m.getStatus())
                .mapToInt(Milestone::getStoryPoints)
                .sum();

        ProjectResponse response = new ProjectResponse();
        response.setProjectId(project.getProjectId());
        response.setManagerId(project.getManagerId());
        response.setName(project.getName());
        response.setDescription(project.getDescription());
        response.setStartDate(project.getStartDate());
        response.setEndDate(project.getEndDate());
        response.setStatus(project.getStatus().name());
        response.setHealth(project.getHealth().name());
        response.setTotalStoryPoints(project.getTotalStoryPoints());
        response.setSpDone(spDone);
        response.setMilestones(milestones);
        return response;
    }

    private ProjectStatus parseProjectStatus(String statusStr, ProjectStatus defaultStatus) {
        if (statusStr == null || statusStr.isBlank()) {
            return defaultStatus;
        }
        try {
            return ProjectStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleViolationException("INVALID_PROJECT_STATUS",
                    "Status must be one of: PLANNED, ACTIVE, ON_HOLD, COMPLETED");
        }
    }

    private MilestoneStatus parseMilestoneStatus(String statusStr) {
        try {
            return MilestoneStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleViolationException("INVALID_MILESTONE_STATUS",
                    "Status must be one of: NOT_STARTED, IN_PROGRESS, DONE");
        }
    }
}
