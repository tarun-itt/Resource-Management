package com.prm.application.service;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.EmployeeDashboardEntry;
import com.prm.application.dto.EmployeeDetailResponse;
import com.prm.application.dto.ResourceDashboardResponse;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Employee;
import com.prm.domain.model.EmployeeSkill;
import com.prm.domain.model.Project;
import com.prm.domain.model.Timesheet;
import com.prm.domain.model.enums.EmployeeStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.EmployeeRepository;
import com.prm.domain.repository.EmployeeSkillRepository;
import com.prm.domain.repository.ProjectRepository;
import com.prm.domain.repository.TimesheetRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Business logic for the Manager's Resource Dashboard (Screen 4.1).
 * All views are strictly scoped to the manager's own team —
 * employees where {@code employee.managerId == managerUserId}.
 */
@Service
public class ManagerDashboardService {

	private static final int RECENT_ACTIVITY_WEEKS = 4;

	private final EmployeeRepository employeeRepository;
	private final EmployeeSkillRepository employeeSkillRepository;
	private final AllocationRepository allocationRepository;
	private final TimesheetRepository timesheetRepository;
	private final ProjectRepository projectRepository;

	public ManagerDashboardService(EmployeeRepository employeeRepository,
			EmployeeSkillRepository employeeSkillRepository,
			AllocationRepository allocationRepository,
			TimesheetRepository timesheetRepository,
			ProjectRepository projectRepository) {
		this.employeeRepository = employeeRepository;
		this.employeeSkillRepository = employeeSkillRepository;
		this.allocationRepository = allocationRepository;
		this.timesheetRepository = timesheetRepository;
		this.projectRepository = projectRepository;
	}

	// ── Dashboard ────────────────────────────────────────────────────────

	/**
	 * Screen 4.1 — Build the Resource Dashboard for the manager's team.
	 * Splits team members into bench and active buckets.
	 */
	public ResourceDashboardResponse buildDashboard(Integer managerUserId) {
		List<Employee> teamMembers = employeeRepository.findByManagerId(managerUserId);

		List<EmployeeDashboardEntry> bench = new ArrayList<>();
		List<EmployeeDashboardEntry> active = new ArrayList<>();

		for (Employee employee : teamMembers) {
			EmployeeDashboardEntry entry = buildDashboardEntry(employee);
			if (employee.getStatus() == EmployeeStatus.BENCH) {
				bench.add(entry);
			} else {
				active.add(entry);
			}
		}

		ResourceDashboardResponse response = new ResourceDashboardResponse();
		response.setBenchEmployees(bench);
		response.setActiveEmployees(active);
		return response;
	}

	/**
	 * Screen 4.1 [D] — Detailed view of a single team member.
	 * Returns allocations and aggregated recent activity tags.
	 */
	public EmployeeDetailResponse getEmployeeDetail(Integer employeeId, Integer managerUserId) {
		Employee employee = employeeRepository.findById(employeeId)
				.orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));

		if (!managerUserId.equals(employee.getManagerId())) {
			throw new BusinessRuleViolationException("ACCESS_DENIED",
					"You can only view employees in your own team");
		}

		LocalDate today = LocalDate.now();
		int utilisation = allocationRepository.calculateOverlappingUtilisation(employeeId, today, today);

		EmployeeDetailResponse response = new EmployeeDetailResponse();
		response.setEmployeeId(employee.getEmployeeId());
		response.setName(employee.getFullName());
		response.setDepartment(employee.getDepartment());
		response.setDesignation(employee.getDesignation());
		response.setStatus(employee.getStatus().name());
		response.setCurrentUtilisation(utilisation);
		response.setProfileSkills(buildSkillNames(employeeId));
		response.setActiveAllocations(buildAllocationResponses(employeeId));
		response.setRecentActivityTags(collectRecentActivityTags(employeeId, today));
		return response;
	}

	// ── Private Helpers ──────────────────────────────────────────────────

	private EmployeeDashboardEntry buildDashboardEntry(Employee employee) {
		LocalDate today = LocalDate.now();
		int utilisation = allocationRepository.calculateOverlappingUtilisation(
				employee.getEmployeeId(), today, today);

		EmployeeDashboardEntry entry = new EmployeeDashboardEntry();
		entry.setEmployeeId(employee.getEmployeeId());
		entry.setName(employee.getFullName());
		entry.setDepartment(employee.getDepartment());
		entry.setStatus(employee.getStatus().name());
		entry.setCurrentUtilisation(utilisation);

		if (employee.getStatus() == EmployeeStatus.BENCH) {
			entry.setSkills(buildSkillNames(employee.getEmployeeId()));
		}
		return entry;
	}

	private List<String> buildSkillNames(Integer employeeId) {
		return employeeSkillRepository.findByEmployeeId(employeeId).stream()
				.map(EmployeeSkill::getSkillName)
				.collect(Collectors.toList());
	}

	private List<AllocationResponse> buildAllocationResponses(Integer employeeId) {
		return allocationRepository.findActiveByEmployeeId(employeeId).stream()
				.map(allocation -> {
					AllocationResponse response = new AllocationResponse();
					response.setAllocationId(allocation.getAllocationId());
					response.setEmployeeId(allocation.getEmployeeId());
					response.setProjectId(allocation.getProjectId());
					response.setUtilisationPercentage(allocation.getUtilisationPercentage());
					response.setFromDate(allocation.getFromDate());
					response.setToDate(allocation.getToDate());
					response.setActive(allocation.isActive());
					projectRepository.findById(allocation.getProjectId())
							.ifPresent(p -> response.setProjectName(p.getName()));
					return response;
				})
				.collect(Collectors.toList());
	}

	private List<String> collectRecentActivityTags(Integer employeeId, LocalDate today) {
		LocalDate since = today.minusWeeks(RECENT_ACTIVITY_WEEKS);
		return timesheetRepository.findByEmployeeIdSince(employeeId, since).stream()
				.flatMap(timesheet -> timesheet.getEntries().stream())
				.flatMap(entry -> entry.getActivityTags().stream())
				.distinct()
				.collect(Collectors.toList());
	}
}
