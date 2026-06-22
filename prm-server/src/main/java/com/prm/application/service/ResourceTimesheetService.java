package com.prm.application.service;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.PendingTimesheetReminder;
import com.prm.application.dto.SubmitTimesheetRequest;
import com.prm.application.dto.TimesheetEntryRequest;
import com.prm.application.dto.TimesheetEntryResponse;
import com.prm.application.dto.TimesheetResponse;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Resource;
import com.prm.domain.model.Project;
import com.prm.domain.model.Timesheet;
import com.prm.domain.model.TimesheetEntry;
import com.prm.domain.model.enums.TimesheetStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.ResourceRepository;
import com.prm.domain.repository.ProjectRepository;
import com.prm.domain.repository.SystemConfigurationRepository;
import com.prm.domain.repository.TimesheetRepository;

import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Business logic for the Employee's timesheet and allocation views (Screens 5.1 — 5.3).
 *
 * Validation rules for timesheet submission:
 * 1. Week start must be a Monday and must not be in the future.
 * 2. A timesheet for the same employee + week cannot be submitted twice.
 * 3. Hours per project cannot exceed {@code allocationPct × maxWeeklyHours / 100}.
 * 4. Total hours across all projects cannot exceed the system max weekly hours.
 * 5. Hours can only be logged for projects the employee was allocated to during that week.
 */
@Service
public class ResourceTimesheetService {

	private final ResourceRepository employeeRepository;
	private final TimesheetRepository timesheetRepository;
	private final AllocationRepository allocationRepository;
	private final ProjectRepository projectRepository;
	private final SystemConfigurationRepository configRepository;

	public ResourceTimesheetService(ResourceRepository employeeRepository,
			TimesheetRepository timesheetRepository,
			AllocationRepository allocationRepository,
			ProjectRepository projectRepository,
			SystemConfigurationRepository configRepository) {
		this.employeeRepository = employeeRepository;
		this.timesheetRepository = timesheetRepository;
		this.allocationRepository = allocationRepository;
		this.projectRepository = projectRepository;
		this.configRepository = configRepository;
	}

	// ── Timesheet Submission ─────────────────────────────────────────────

	/**
	 * Screen 5.1 — Submit a weekly timesheet.
	 * Validates all business rules before persisting.
	 * Throws a {@link BusinessRuleViolationException} if the employee's timesheet
	 * access has been frozen due to missed reminders (Notification 1 flow).
	 */
	public TimesheetResponse submitTimesheet(Integer employeeId, SubmitTimesheetRequest request) {
		Resource employee = employeeRepository.findById(employeeId)
				.orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

		// Notification 1 — freeze check
		if (employee.isTimesheetFrozen()) {
			throw new BusinessRuleViolationException("TIMESHEET_ACCESS_FROZEN",
					"Your timesheet access has been restricted due to a missed submission. "
					+ "Please contact your reporting manager to restore access.");
		}

		LocalDate weekStart = request.getWeekStart();
		validateWeekStart(weekStart);
		assertNoDuplicateSubmission(employeeId, weekStart);

		int maxWeeklyHours = fetchMaxWeeklyHours();
		LocalDate weekEnd = weekStart.plusDays(6);

		Map<Integer, Allocation> allocatedProjects = loadWeekAllocations(employeeId, weekStart, weekEnd);
		validateEntryProjects(request.getEntries(), allocatedProjects);
		validateHoursPerProject(request.getEntries(), allocatedProjects, maxWeeklyHours);
		validateTotalHours(request.getEntries(), maxWeeklyHours);

		Timesheet timesheet = buildTimesheet(employeeId, weekStart, request.getEntries());
		Timesheet saved = timesheetRepository.save(timesheet);
		return buildTimesheetResponse(saved, employee.getFullName());
	}

	// ── Read Views ───────────────────────────────────────────────────────

	/**
	 * Screen 5.2 — List all timesheets (with entries) for the employee.
	 */
	public List<TimesheetResponse> getMyTimesheets(Integer employeeId) {
		Resource employee = employeeRepository.findById(employeeId)
				.orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

		return timesheetRepository.findByUserId(employeeId).stream()
				.map(ts -> buildTimesheetResponse(ts, employee.getFullName()))
				.collect(Collectors.toList());
	}

	/**
	 * Screen 5.2 [V] — Detailed view of a single timesheet.
	 * Enforces that the timesheet belongs to the requesting employee.
	 */
	public TimesheetResponse getTimesheetDetail(Integer employeeId, Integer timesheetId) {
		Resource employee = employeeRepository.findById(employeeId)
				.orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

		Timesheet timesheet = timesheetRepository.findById(timesheetId)
				.orElseThrow(() -> new ResourceNotFoundException("Timesheet", String.valueOf(timesheetId)));

		if (!employeeId.equals(timesheet.getUserId())) {
			throw new BusinessRuleViolationException("ACCESS_DENIED",
					"You can only view your own timesheets");
		}
		return buildTimesheetResponse(timesheet, employee.getFullName());
	}

	/**
	 * Screen 5.3 — List all active allocations for the employee.
	 */
	public List<AllocationResponse> getMyAllocations(Integer employeeId) {
		employeeRepository.findById(employeeId)
				.orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

		return allocationRepository.findActiveByUserId(employeeId).stream()
				.map(this::buildAllocationResponse)
				.collect(Collectors.toList());
	}

	/**
	 * Screen 5 reminder — Check whether the employee has a missing timesheet
	 * for the most recently completed week.
	 */
	public PendingTimesheetReminder getPendingReminder(Integer employeeId) {
		LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
		boolean submitted = timesheetRepository.existsByUserIdAndWeekStart(employeeId, lastWeekStart);

		Resource employee = employeeRepository.findById(employeeId)
				.orElseThrow(() -> new ResourceNotFoundException("Resource not found: " + employeeId));

		PendingTimesheetReminder reminder = new PendingTimesheetReminder();
		reminder.setHasPending(!submitted);
		reminder.setTimesheetFrozen(employee.isTimesheetFrozen());
		if (!submitted) {
			reminder.setPendingWeekStart(lastWeekStart);
		}
		return reminder;
	}

	// ── Validation Helpers ───────────────────────────────────────────────

	private void validateWeekStart(LocalDate weekStart) {
		if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY) {
			throw new BusinessRuleViolationException("INVALID_WEEK_START",
					"Week start must be a Monday");
		}
		if (weekStart.isAfter(LocalDate.now())) {
			throw new BusinessRuleViolationException("FUTURE_WEEK",
					"Cannot submit a timesheet for a future week");
		}
	}

	private void assertNoDuplicateSubmission(Integer employeeId, LocalDate weekStart) {
		if (timesheetRepository.existsByUserIdAndWeekStart(employeeId, weekStart)) {
			throw new BusinessRuleViolationException("DUPLICATE_TIMESHEET",
					"A timesheet for week " + weekStart + " has already been submitted");
		}
	}

	private void validateEntryProjects(List<TimesheetEntryRequest> entries,
			Map<Integer, Allocation> allocatedProjects) {
		for (TimesheetEntryRequest entry : entries) {
			if (!allocatedProjects.containsKey(entry.getProjectId())) {
				throw new BusinessRuleViolationException("NOT_ALLOCATED",
						"You were not allocated to project ID " + entry.getProjectId()
								+ " during this week");
			}
		}
	}

	private void validateHoursPerProject(List<TimesheetEntryRequest> entries,
			Map<Integer, Allocation> allocatedProjects, int maxWeeklyHours) {
		for (TimesheetEntryRequest entry : entries) {
			Allocation allocation = allocatedProjects.get(entry.getProjectId());
			int maxForProject = (allocation.getUtilisationPercentage() * maxWeeklyHours) / 100;
			if (entry.getHoursLogged() > maxForProject) {
				throw new BusinessRuleViolationException("HOURS_EXCEED_ALLOCATION",
						"Hours logged for project " + entry.getProjectId()
								+ " exceed the maximum allowed (" + maxForProject + " hrs based on "
								+ allocation.getUtilisationPercentage() + "% allocation)");
			}
		}
	}

	private void validateTotalHours(List<TimesheetEntryRequest> entries, int maxWeeklyHours) {
		int total = entries.stream().mapToInt(TimesheetEntryRequest::getHoursLogged).sum();
		if (total > maxWeeklyHours) {
			throw new BusinessRuleViolationException("TOTAL_HOURS_EXCEEDED",
					"Total hours (" + total + ") exceed the maximum weekly hours (" + maxWeeklyHours + ")");
		}
	}

	// ── Build Helpers ────────────────────────────────────────────────────

	private Map<Integer, Allocation> loadWeekAllocations(Integer employeeId,
			LocalDate weekStart, LocalDate weekEnd) {
		return allocationRepository.findByUserIdOverlappingDates(employeeId, weekStart, weekEnd)
				.stream()
				.collect(Collectors.toMap(Allocation::getProjectId, a -> a, (a, b) -> a));
	}

	private Timesheet buildTimesheet(Integer employeeId, LocalDate weekStart,
			List<TimesheetEntryRequest> entryRequests) {
		int totalHours = entryRequests.stream().mapToInt(TimesheetEntryRequest::getHoursLogged).sum();

		Timesheet timesheet = new Timesheet();
		timesheet.setUserId(employeeId);
		timesheet.setWeekStart(weekStart);
		timesheet.setTotalHours(totalHours);
		timesheet.setStatus(TimesheetStatus.SUBMITTED);
		timesheet.setSubmittedAt(LocalDateTime.now());

		List<TimesheetEntry> entries = new ArrayList<>();
		for (TimesheetEntryRequest request : entryRequests) {
			TimesheetEntry entry = new TimesheetEntry();
			entry.setProjectId(request.getProjectId());
			entry.setHoursLogged(request.getHoursLogged());
			entry.setActivityTags(request.getActivityTags());
			entries.add(entry);
		}
		timesheet.setEntries(entries);
		return timesheet;
	}

	private TimesheetResponse buildTimesheetResponse(Timesheet timesheet, String employeeName) {
		TimesheetResponse response = new TimesheetResponse();
		response.setTimesheetId(timesheet.getTimesheetId());
		response.setEmployeeId(timesheet.getUserId());
		response.setEmployeeName(employeeName);
		response.setWeekStart(timesheet.getWeekStart());
		response.setTotalHours(timesheet.getTotalHours());
		response.setStatus(timesheet.getStatus().name());
		response.setSubmittedAt(timesheet.getSubmittedAt());
		response.setEntries(buildEntryResponses(timesheet));
		return response;
	}

	private List<TimesheetEntryResponse> buildEntryResponses(Timesheet timesheet) {
		return timesheet.getEntries().stream()
				.map(entry -> {
					TimesheetEntryResponse response = new TimesheetEntryResponse();
					response.setEntryId(entry.getEntryId());
					response.setProjectId(entry.getProjectId());
					response.setProjectName(resolveProjectName(entry.getProjectId()));
					response.setHoursLogged(entry.getHoursLogged());
					response.setActivityTags(entry.getActivityTags());
					return response;
				})
				.collect(Collectors.toList());
	}

	private AllocationResponse buildAllocationResponse(Allocation allocation) {
		AllocationResponse response = new AllocationResponse();
		response.setAllocationId(allocation.getAllocationId());
		response.setEmployeeId(allocation.getUserId());
		response.setProjectId(allocation.getProjectId());
		response.setProjectName(resolveProjectName(allocation.getProjectId()));
		response.setUtilisationPercentage(allocation.getUtilisationPercentage());
		response.setFromDate(allocation.getFromDate());
		response.setToDate(allocation.getToDate());
		response.setActive(allocation.isActive());
		return response;
	}

	private String resolveProjectName(Integer projectId) {
		return projectRepository.findById(projectId)
				.map(Project::getName)
				.orElse("Unknown Project");
	}

	private int fetchMaxWeeklyHours() {
		return configRepository.findConfiguration()
				.map(config -> config.getMaxWeeklyHours())
				.orElse(40);
	}
}
