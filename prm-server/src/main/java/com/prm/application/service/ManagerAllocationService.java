package com.prm.application.service;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.CreateAllocationRequest;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Employee;
import com.prm.domain.model.Project;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.EmployeeRepository;
import com.prm.domain.repository.ProjectRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Business logic for Manager-initiated allocation actions (Screens 4.2).
 *
 * Wraps {@link AllocationService} and enforces two additional ownership rules:
 * 1. The target project must be managed by the requesting manager.
 * 2. The target employee must be in the requesting manager's team.
 */
@Service
public class ManagerAllocationService {

	private final AllocationService allocationService;
	private final AllocationRepository allocationRepository;
	private final ProjectRepository projectRepository;
	private final EmployeeRepository employeeRepository;

	public ManagerAllocationService(AllocationService allocationService,
			AllocationRepository allocationRepository,
			ProjectRepository projectRepository,
			EmployeeRepository employeeRepository) {
		this.allocationService = allocationService;
		this.allocationRepository = allocationRepository;
		this.projectRepository = projectRepository;
		this.employeeRepository = employeeRepository;
	}

	// ── Allocation Management ────────────────────────────────────────────

	/**
	 * Screen 4.2 (direct allocation) — Create a new allocation.
	 * Enforces manager ownership of both the project and the employee.
	 */
	public AllocationResponse createAllocation(CreateAllocationRequest request, Integer managerUserId) {
		assertProjectBelongsToManager(request.getProjectId(), managerUserId);
		assertEmployeeBelongsToTeam(request.getEmployeeId(), managerUserId);
		return allocationService.createAllocation(request);
	}

	/**
	 * Screen 4.2 option 3 — End an active allocation.
	 * Only the manager who owns the project may end its allocations.
	 */
	public void endAllocation(Integer allocationId, Integer managerUserId) {
		Allocation allocation = allocationRepository.findById(allocationId)
				.orElseThrow(() -> new ResourceNotFoundException("Allocation", String.valueOf(allocationId)));
		assertProjectBelongsToManager(allocation.getProjectId(), managerUserId);
		allocationService.endAllocation(allocationId);
	}

	/**
	 * Return all active allocations on a project owned by this manager.
	 */
	public List<AllocationResponse> getAllocationsByProject(Integer projectId, Integer managerUserId) {
		assertProjectBelongsToManager(projectId, managerUserId);
		return allocationService.getAllocationsByProject(projectId);
	}

	// ── Private Guards ───────────────────────────────────────────────────

	private void assertProjectBelongsToManager(Integer projectId, Integer managerUserId) {
		Project project = projectRepository.findById(projectId)
				.orElseThrow(() -> new ResourceNotFoundException("Project", String.valueOf(projectId)));
		if (!managerUserId.equals(project.getManagerId())) {
			throw new BusinessRuleViolationException("ACCESS_DENIED",
					"You can only manage allocations on your own projects");
		}
	}

	private void assertEmployeeBelongsToTeam(Integer employeeId, Integer managerUserId) {
		Employee employee = employeeRepository.findById(employeeId)
				.orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));
		if (!managerUserId.equals(employee.getManagerId())) {
			throw new BusinessRuleViolationException("ACCESS_DENIED",
					"You can only allocate employees from your own team");
		}
	}
}
