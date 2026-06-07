package com.prm.application.service;

import com.prm.application.dto.TeamTimesheetEntry;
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
}
