package com.prm.application.service;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.ManagerMilestoneEntry;
import com.prm.application.dto.ManagerProjectDetailResponse;
import com.prm.application.dto.ProjectResponse;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Milestone;
import com.prm.domain.model.Project;
import com.prm.domain.model.Timesheet;
import com.prm.domain.model.enums.MilestoneStatus;
import com.prm.domain.model.enums.ProjectStatus;
import com.prm.domain.repository.MilestoneRepository;
import com.prm.domain.repository.ProjectRepository;
import com.prm.domain.repository.SystemConfigurationRepository;
import com.prm.domain.repository.TimesheetRepository;

import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Business logic for the Manager's project views (Screens 4.3).
 * All project access is scoped to projects managed by the requesting manager.
 */
@Service
public class ManagerProjectService {

	private final ProjectRepository projectRepository;
	private final MilestoneRepository milestoneRepository;
	private final AllocationService allocationService;
	private final TimesheetRepository timesheetRepository;
	private final SystemConfigurationRepository configRepository;

	public ManagerProjectService(ProjectRepository projectRepository,
			MilestoneRepository milestoneRepository,
			AllocationService allocationService,
			TimesheetRepository timesheetRepository,
			SystemConfigurationRepository configRepository) {
		this.projectRepository = projectRepository;
		this.milestoneRepository = milestoneRepository;
		this.allocationService = allocationService;
		this.timesheetRepository = timesheetRepository;
		this.configRepository = configRepository;
	}

	// ── Project Views ────────────────────────────────────────────────────

	/**
	 * Screen 4.3 — List all projects managed by this manager.
	 */
	public List<ProjectResponse> getMyProjects(Integer managerUserId) {
		return projectRepository.findByManagerId(managerUserId).stream()
				.map(project -> {
					List<Milestone> milestones = milestoneRepository.findByProjectId(project.getProjectId());
					return buildProjectResponse(project, milestones);
				})
				.collect(Collectors.toList());
	}

	/**
	 * Screen 4.3 detail — Full project detail with milestones, allocations, and risk flags.
	 */
	public ManagerProjectDetailResponse getProjectDetail(Integer projectId, Integer managerUserId) {
		Project project = projectRepository.findById(projectId)
				.orElseThrow(() -> new ResourceNotFoundException("Project", String.valueOf(projectId)));

		if (!managerUserId.equals(project.getManagerId())) {
			throw new BusinessRuleViolationException("ACCESS_DENIED",
					"You can only view details of your own projects");
		}

		LocalDate today = LocalDate.now();
		List<Milestone> milestones = milestoneRepository.findByProjectId(projectId);
		List<AllocationResponse> allocations = allocationService.getAllocationsByProject(projectId);

		ManagerProjectDetailResponse response = new ManagerProjectDetailResponse();
		response.setProjectId(project.getProjectId());
		response.setName(project.getName());
		response.setDescription(project.getDescription());
		response.setStartDate(project.getStartDate());
		response.setEndDate(project.getEndDate());
		response.setStatus(project.getStatus().name());
		response.setHealth(project.getHealth().name());
		response.setTotalStoryPoints(project.getTotalStoryPoints());
		response.setSpDone(sumDoneStoryPoints(milestones));
		response.setMilestones(buildMilestoneEntries(milestones, today));
		response.setAllocations(allocations);
		response.setRiskFlags(computeRiskFlags(project, milestones, allocations, today));
		return response;
	}

	// ── Private Helpers ──────────────────────────────────────────────────

	private ProjectResponse buildProjectResponse(Project project, List<Milestone> milestones) {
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
		response.setSpDone(sumDoneStoryPoints(milestones));
		response.setMilestones(milestones);
		return response;
	}

	private int sumDoneStoryPoints(List<Milestone> milestones) {
		return milestones.stream()
				.filter(m -> MilestoneStatus.DONE == m.getStatus())
				.mapToInt(Milestone::getStoryPoints)
				.sum();
	}

	private List<ManagerMilestoneEntry> buildMilestoneEntries(List<Milestone> milestones, LocalDate today) {
		return milestones.stream()
				.map(milestone -> {
					ManagerMilestoneEntry entry = new ManagerMilestoneEntry();
					entry.setMilestoneId(milestone.getMilestoneId());
					entry.setTitle(milestone.getTitle());
					entry.setDueDate(milestone.getDueDate());
					entry.setStoryPoints(milestone.getStoryPoints());
					entry.setStatus(milestone.getStatus().name());
					entry.setOverdue(isOverdue(milestone, today));
					return entry;
				})
				.collect(Collectors.toList());
	}

	private boolean isOverdue(Milestone milestone, LocalDate today) {
		return milestone.getDueDate().isBefore(today) && milestone.getStatus() != MilestoneStatus.DONE;
	}

	private List<String> computeRiskFlags(Project project, List<Milestone> milestones,
			List<AllocationResponse> allocations, LocalDate today) {
		List<String> flags = new ArrayList<>();
		addMilestoneRiskFlags(flags, milestones, today);
		addAllocationRiskFlags(flags, project, allocations);
		addTimesheetRiskFlags(flags, allocations, project.getProjectId(), today);
		return flags;
	}

	private void addMilestoneRiskFlags(List<String> flags, List<Milestone> milestones, LocalDate today) {
		for (Milestone milestone : milestones) {
			if (isOverdue(milestone, today)) {
				long daysOverdue = ChronoUnit.DAYS.between(milestone.getDueDate(), today);
				flags.add(milestone.getTitle() + " milestone is " + daysOverdue + " day(s) overdue");
			}
		}
	}

	private void addAllocationRiskFlags(List<String> flags, Project project,
			List<AllocationResponse> allocations) {
		if (project.getStatus() == ProjectStatus.ACTIVE && allocations.isEmpty()) {
			flags.add("No resources currently allocated to this active project");
		}
	}

	private void addTimesheetRiskFlags(List<String> flags, List<AllocationResponse> allocations,
			Integer projectId, LocalDate today) {
		int maxWeeklyHours = configRepository.findConfiguration()
				.map(config -> config.getMaxWeeklyHours())
				.orElse(40);
		LocalDate lastWeekStart = today.with(DayOfWeek.MONDAY).minusWeeks(1);

		for (AllocationResponse allocation : allocations) {
			Optional<Timesheet> lastWeekTimesheet =
					timesheetRepository.findByEmployeeIdAndWeekStart(allocation.getEmployeeId(), lastWeekStart);
			if (lastWeekTimesheet.isEmpty()) {
				flags.add(allocation.getEmployeeName() + " did not submit a timesheet last week");
				continue;
			}
			int hoursOnProject = sumHoursForProject(lastWeekTimesheet.get(), projectId);
			int expectedHours = (allocation.getUtilisationPercentage() * maxWeeklyHours) / 100;
			if (expectedHours > 0 && hoursOnProject < expectedHours / 2) {
				flags.add(allocation.getEmployeeName() + " logged only " + hoursOnProject
						+ " of expected " + expectedHours + " hours last week");
			}
		}
	}

	private int sumHoursForProject(Timesheet timesheet, Integer projectId) {
		return timesheet.getEntries().stream()
				.filter(entry -> projectId.equals(entry.getProjectId()))
				.mapToInt(entry -> entry.getHoursLogged())
				.sum();
	}
}
