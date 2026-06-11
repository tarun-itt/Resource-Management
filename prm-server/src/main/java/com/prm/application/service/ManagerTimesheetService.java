package com.prm.application.service;

import com.prm.application.dto.TeamTimesheetEntry;
import com.prm.application.dto.TimesheetEntryResponse;
import com.prm.application.dto.TimesheetResponse;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Employee;
import com.prm.domain.model.Project;
import com.prm.domain.model.Timesheet;
import com.prm.domain.model.TimesheetEntry;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.EmployeeRepository;
import com.prm.domain.repository.ProjectRepository;
import com.prm.domain.repository.TimesheetRepository;

import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Business logic for the Manager's team timesheets view (Screen 4.4).
 *
 * For a given week, returns one row per (employee, project) combination.
 * Employees who did not submit a timesheet appear with {@code status = "MISSED"}
 * and zero hours for each project they were actively allocated to.
 */
@Service
public class ManagerTimesheetService {

	private final EmployeeRepository employeeRepository;
	private final TimesheetRepository timesheetRepository;
	private final AllocationRepository allocationRepository;
	private final ProjectRepository projectRepository;

	public ManagerTimesheetService(EmployeeRepository employeeRepository,
			TimesheetRepository timesheetRepository,
			AllocationRepository allocationRepository,
			ProjectRepository projectRepository) {
		this.employeeRepository = employeeRepository;
		this.timesheetRepository = timesheetRepository;
		this.allocationRepository = allocationRepository;
		this.projectRepository = projectRepository;
	}

	// ── Timesheet View ───────────────────────────────────────────────────

	/**
	 * Screen 4.4 — Return timesheet rows for the manager's team.
	 * Defaults to the current week's Monday when weekStart is null.
	 */
	public List<TeamTimesheetEntry> getTeamTimesheets(Integer managerUserId, LocalDate weekStart) {
		LocalDate resolvedWeekStart = weekStart != null
				? weekStart
				: LocalDate.now().with(DayOfWeek.MONDAY);

		List<Employee> teamMembers = employeeRepository.findByManagerId(managerUserId);
		if (teamMembers.isEmpty()) {
			return new ArrayList<>();
		}

		List<Integer> employeeIds = teamMembers.stream()
				.map(Employee::getEmployeeId)
				.collect(Collectors.toList());

		Map<Integer, Employee> employeeById = teamMembers.stream()
				.collect(Collectors.toMap(Employee::getEmployeeId, e -> e));

		List<Timesheet> submitted = timesheetRepository.findByEmployeeIdsAndWeekStart(
				employeeIds, resolvedWeekStart);
		Set<Integer> employeesWithTimesheets = submitted.stream()
				.map(Timesheet::getEmployeeId)
				.collect(Collectors.toSet());

		List<TeamTimesheetEntry> result = new ArrayList<>();
		result.addAll(buildSubmittedEntries(submitted, employeeById, resolvedWeekStart));
		result.addAll(buildMissedEntries(teamMembers, employeesWithTimesheets, resolvedWeekStart));
		return result;
	}

	// ── Employee Detail (Screen 4.4 [V]) ───────────────────────────────────

	/**
	 * Screen 4.4 [V] — Detailed timesheet for a single team member for a given week.
	 *
	 * <p>Enforces that the requested employee belongs to the manager's own team.
	 * Returns the full timesheet with per-project hours and activity tags,
	 * or a MISSED summary when no timesheet was submitted.
	 *
	 * @param managerUserId authenticated manager's user ID (for team scoping)
	 * @param employeeId    the employee to inspect
	 * @param weekStart     week to retrieve; defaults to the current Monday when null
	 * @return timesheet detail for the employee and week
	 */
	public TimesheetResponse getEmployeeTimesheetDetail(Integer managerUserId,
			Integer employeeId, LocalDate weekStart) {

		LocalDate resolvedWeekStart = weekStart != null
				? weekStart
				: LocalDate.now().with(DayOfWeek.MONDAY);

		Employee employee = employeeRepository.findById(employeeId)
				.orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

		// Enforce team-scoping: manager can only view their own team members
		if (!managerUserId.equals(employee.getManagerId())) {
			throw new BusinessRuleViolationException("ACCESS_DENIED",
					"You can only view timesheets for employees in your own team");
		}

		Optional<Timesheet> timesheetOpt = timesheetRepository
				.findByEmployeeIdAndWeekStart(employeeId, resolvedWeekStart);

		if (timesheetOpt.isPresent()) {
			return buildTimesheetResponse(timesheetOpt.get(), employee.getFullName());
		}

		// No submission — return a MISSED summary
		return buildMissedTimesheetResponse(employee, resolvedWeekStart);
	}

	// ── Private Helpers ──────────────────────────────────────────────────

	private List<TeamTimesheetEntry> buildSubmittedEntries(List<Timesheet> timesheets,
			Map<Integer, Employee> employeeById, LocalDate weekStart) {
		List<TeamTimesheetEntry> entries = new ArrayList<>();
		for (Timesheet timesheet : timesheets) {
			Employee employee = employeeById.get(timesheet.getEmployeeId());
			for (TimesheetEntry timesheetEntry : timesheet.getEntries()) {
				entries.add(buildSubmittedEntry(timesheet, timesheetEntry, employee, weekStart));
			}
		}
		return entries;
	}

	private TeamTimesheetEntry buildSubmittedEntry(Timesheet timesheet, TimesheetEntry entry,
			Employee employee, LocalDate weekStart) {
		TeamTimesheetEntry row = new TeamTimesheetEntry();
		row.setEmployeeId(employee.getEmployeeId());
		row.setEmployeeName(employee.getFullName());
		row.setProjectId(entry.getProjectId());
		row.setProjectName(resolveProjectName(entry.getProjectId()));
		row.setHoursLogged(entry.getHoursLogged());
		row.setWeekStart(weekStart);
		row.setStatus(timesheet.getStatus().name());
		row.setActivityTags(entry.getActivityTags());
		return row;
	}

	private List<TeamTimesheetEntry> buildMissedEntries(List<Employee> teamMembers,
			Set<Integer> employeesWithTimesheets, LocalDate weekStart) {
		LocalDate weekEnd = weekStart.plusDays(6);
		List<TeamTimesheetEntry> entries = new ArrayList<>();

		for (Employee employee : teamMembers) {
			if (employeesWithTimesheets.contains(employee.getEmployeeId())) {
				continue;
			}
			List<Allocation> weeklyAllocations = allocationRepository
					.findActiveByEmployeeId(employee.getEmployeeId())
					.stream()
					.filter(a -> isAllocationActiveInWeek(a, weekStart, weekEnd))
					.collect(Collectors.toList());

			for (Allocation allocation : weeklyAllocations) {
				entries.add(buildMissedEntry(employee, allocation, weekStart));
			}
		}
		return entries;
	}

	private TeamTimesheetEntry buildMissedEntry(Employee employee, Allocation allocation,
			LocalDate weekStart) {
		TeamTimesheetEntry row = new TeamTimesheetEntry();
		row.setEmployeeId(employee.getEmployeeId());
		row.setEmployeeName(employee.getFullName());
		row.setProjectId(allocation.getProjectId());
		row.setProjectName(resolveProjectName(allocation.getProjectId()));
		row.setHoursLogged(0);
		row.setWeekStart(weekStart);
		row.setStatus("MISSED");
		row.setActivityTags(new ArrayList<>());
		return row;
	}

	private boolean isAllocationActiveInWeek(Allocation allocation, LocalDate weekStart, LocalDate weekEnd) {
		return !allocation.getFromDate().isAfter(weekEnd) && !allocation.getToDate().isBefore(weekStart);
	}

	private String resolveProjectName(Integer projectId) {
		return projectRepository.findById(projectId)
				.map(Project::getName)
				.orElse("Unknown Project");
	}

	private TimesheetResponse buildTimesheetResponse(Timesheet timesheet, String employeeName) {
		TimesheetResponse response = new TimesheetResponse();
		response.setTimesheetId(timesheet.getTimesheetId());
		response.setEmployeeId(timesheet.getEmployeeId());
		response.setEmployeeName(employeeName);
		response.setWeekStart(timesheet.getWeekStart());
		response.setTotalHours(timesheet.getTotalHours());
		response.setStatus(timesheet.getStatus().name());
		response.setSubmittedAt(timesheet.getSubmittedAt());
		response.setEntries(timesheet.getEntries().stream()
				.map(entry -> {
					TimesheetEntryResponse r = new TimesheetEntryResponse();
					r.setEntryId(entry.getEntryId());
					r.setProjectId(entry.getProjectId());
					r.setProjectName(resolveProjectName(entry.getProjectId()));
					r.setHoursLogged(entry.getHoursLogged());
					r.setActivityTags(entry.getActivityTags());
					return r;
				})
				.collect(Collectors.toList()));
		return response;
	}

	private TimesheetResponse buildMissedTimesheetResponse(Employee employee, LocalDate weekStart) {
		TimesheetResponse response = new TimesheetResponse();
		response.setEmployeeId(employee.getEmployeeId());
		response.setEmployeeName(employee.getFullName());
		response.setWeekStart(weekStart);
		response.setTotalHours(0);
		response.setStatus("MISSED");
		response.setEntries(new ArrayList<>());
		return response;
	}
}
