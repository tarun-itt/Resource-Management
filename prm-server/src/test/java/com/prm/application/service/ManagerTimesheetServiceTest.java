package com.prm.application.service;

import com.prm.application.dto.BlockedResourceEntry;
import com.prm.application.dto.TeamTimesheetEntry;
import com.prm.application.dto.TimesheetResponse;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Resource;
import com.prm.domain.model.Timesheet;
import com.prm.domain.model.TimesheetEntry;
import com.prm.domain.model.enums.ResourceStatus;
import com.prm.domain.model.enums.TimesheetStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.ProjectRepository;
import com.prm.domain.repository.ResourceRepository;
import com.prm.domain.repository.TimesheetRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ManagerTimesheetService")
class ManagerTimesheetServiceTest {

	@Mock private ResourceRepository employeeRepository;
	@Mock private TimesheetRepository timesheetRepository;
	@Mock private AllocationRepository allocationRepository;
	@Mock private ProjectRepository projectRepository;
	@Mock private EmailService emailService;

	@InjectMocks
	private ManagerTimesheetService service;

	private static final int MANAGER_ID  = 10;
	private static final int EMPLOYEE_ID = 1;
	private static final int PROJECT_ID  = 101;

	private final LocalDate THIS_MONDAY = LocalDate.now().with(DayOfWeek.MONDAY);
	private final LocalDate LAST_MONDAY = THIS_MONDAY.minusWeeks(1);

	private Resource employee;
	private Resource manager;

	@BeforeEach
	void setUp() {
		employee = buildEmployee(EMPLOYEE_ID, MANAGER_ID, false);
		manager  = buildEmployee(MANAGER_ID, null, false);
	}

	// ── getTeamTimesheets ─────────────────────────────────────────────────

	@Nested
	@DisplayName("getTeamTimesheets()")
	class GetTeamTimesheets {

		@Test
		@DisplayName("returns empty list when manager has no team members")
		void returnsEmptyForNoTeam() {
			when(employeeRepository.findByManagerId(MANAGER_ID)).thenReturn(new ArrayList<>());

			List<TeamTimesheetEntry> result = service.getTeamTimesheets(MANAGER_ID, THIS_MONDAY);

			assertThat(result).isEmpty();
		}

		@Test
		@DisplayName("returns MISSED rows for employees who did not submit")
		void returnsMissedRowsForNonSubmitters() {
			Allocation alloc = buildAllocation(EMPLOYEE_ID, PROJECT_ID);
			when(employeeRepository.findByManagerId(MANAGER_ID)).thenReturn(List.of(employee));
			when(timesheetRepository.findByUserIdsAndWeekStart(any(), eq(THIS_MONDAY)))
					.thenReturn(new ArrayList<>());
			when(allocationRepository.findActiveByUserId(EMPLOYEE_ID)).thenReturn(List.of(alloc));
			when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.empty());

			List<TeamTimesheetEntry> result = service.getTeamTimesheets(MANAGER_ID, THIS_MONDAY);

			assertThat(result).hasSize(1);
			assertThat(result.get(0).getStatus()).isEqualTo("MISSED");
			assertThat(result.get(0).getHoursLogged()).isZero();
			assertThat(result.get(0).getEmployeeId()).isEqualTo(EMPLOYEE_ID);
		}

		@Test
		@DisplayName("returns submitted rows with correct hours")
		void returnsSubmittedRows() {
			Timesheet ts = buildTimesheet(5, EMPLOYEE_ID, THIS_MONDAY, 32);
			when(employeeRepository.findByManagerId(MANAGER_ID)).thenReturn(List.of(employee));
			when(timesheetRepository.findByUserIdsAndWeekStart(any(), eq(THIS_MONDAY)))
					.thenReturn(List.of(ts));
			when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.empty());

			List<TeamTimesheetEntry> result = service.getTeamTimesheets(MANAGER_ID, THIS_MONDAY);

			assertThat(result).hasSize(1);
			assertThat(result.get(0).getStatus()).isEqualTo("SUBMITTED");
			assertThat(result.get(0).getHoursLogged()).isEqualTo(32);
		}

		@Test
		@DisplayName("defaults to current Monday when weekStart is null")
		void defaultsToCurrentMondayWhenNull() {
			when(employeeRepository.findByManagerId(MANAGER_ID)).thenReturn(new ArrayList<>());

			service.getTeamTimesheets(MANAGER_ID, null);

			verify(timesheetRepository).findByUserIdsAndWeekStart(any(), eq(THIS_MONDAY));
		}
	}

	// ── getEmployeeTimesheetDetail ────────────────────────────────────────

	@Nested
	@DisplayName("getEmployeeTimesheetDetail()")
	class GetEmployeeTimesheetDetail {

		@Test
		@DisplayName("returns submitted timesheet for own team member")
		void returnsTimesheetForOwnEmployee() {
			Timesheet ts = buildTimesheet(7, EMPLOYEE_ID, LAST_MONDAY, 40);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));
			when(timesheetRepository.findByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(Optional.of(ts));
			when(projectRepository.findById(any())).thenReturn(Optional.empty());

			TimesheetResponse result = service.getEmployeeTimesheetDetail(MANAGER_ID, EMPLOYEE_ID, LAST_MONDAY);

			assertThat(result.getTimesheetId()).isEqualTo(7);
			assertThat(result.getTotalHours()).isEqualTo(40);
		}

		@Test
		@DisplayName("returns MISSED summary when employee has no timesheet for the week")
		void returnsMissedWhenNoTimesheetForWeek() {
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));
			when(timesheetRepository.findByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(Optional.empty());

			TimesheetResponse result = service.getEmployeeTimesheetDetail(MANAGER_ID, EMPLOYEE_ID, LAST_MONDAY);

			assertThat(result.getStatus()).isEqualTo("MISSED");
			assertThat(result.getTotalHours()).isZero();
		}

		@Test
		@DisplayName("rejects access to employee belonging to a different manager")
		void rejectsCrossManagerAccess() {
			Resource otherManagerEmployee = buildEmployee(EMPLOYEE_ID, 99, false); // manager 99, not MANAGER_ID
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(otherManagerEmployee));

			assertThatThrownBy(() ->
					service.getEmployeeTimesheetDetail(MANAGER_ID, EMPLOYEE_ID, LAST_MONDAY))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("ACCESS_DENIED");
		}

		@Test
		@DisplayName("throws ResourceNotFoundException for unknown employee")
		void throwsForUnknownEmployee() {
			when(employeeRepository.findById(999)).thenReturn(Optional.empty());

			assertThatThrownBy(() ->
					service.getEmployeeTimesheetDetail(MANAGER_ID, 999, LAST_MONDAY))
					.isInstanceOf(ResourceNotFoundException.class);
		}
	}

	// ── getBlockedResources ───────────────────────────────────────────────

	@Nested
	@DisplayName("getBlockedResources()")
	class GetBlockedResources {

		@Test
		@DisplayName("returns frozen team members for the manager")
		void returnsFrozenTeamMembers() {
			Resource frozen1 = buildEmployee(2, MANAGER_ID, true);
			frozen1.setEmail("emp2@test.com");
			frozen1.setFrozenAt(LocalDateTime.now().minusDays(2));

			Resource frozen2 = buildEmployee(3, MANAGER_ID, true);
			frozen2.setEmail("emp3@test.com");
			frozen2.setFrozenAt(LocalDateTime.now().minusDays(1));

			when(employeeRepository.findFrozenByManagerId(MANAGER_ID))
					.thenReturn(List.of(frozen1, frozen2));

			List<BlockedResourceEntry> result = service.getBlockedResources(MANAGER_ID);

			assertThat(result).hasSize(2);
			assertThat(result.get(0).getEmployeeId()).isEqualTo(2);
			assertThat(result.get(1).getEmployeeId()).isEqualTo(3);
		}

		@Test
		@DisplayName("returns empty list when no team members are frozen")
		void returnsEmptyWhenNoneFrozen() {
			when(employeeRepository.findFrozenByManagerId(MANAGER_ID))
					.thenReturn(new ArrayList<>());

			assertThat(service.getBlockedResources(MANAGER_ID)).isEmpty();
		}
	}

	// ── unblockResource ───────────────────────────────────────────────────

	@Nested
	@DisplayName("unblockResource()")
	class UnblockResource {

		@Test
		@DisplayName("unfreezes access and sends email for own frozen team member")
		void unfreezesOwnFrozenEmployee() {
			employee.setTimesheetFrozen(true);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));
			when(employeeRepository.findById(MANAGER_ID)).thenReturn(Optional.of(manager));

			service.unblockResource(MANAGER_ID, EMPLOYEE_ID);

			verify(employeeRepository).setTimesheetFrozen(EMPLOYEE_ID, false);
			verify(emailService).sendTimesheetUnfreezeNotification(employee, manager);
		}

		@Test
		@DisplayName("rejects unblocking employee from a different manager's team")
		void rejectsCrossManagerUnblock() {
			Resource wrongTeamEmployee = buildEmployee(EMPLOYEE_ID, 99, true); // different manager
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(wrongTeamEmployee));

			assertThatThrownBy(() -> service.unblockResource(MANAGER_ID, EMPLOYEE_ID))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("ACCESS_DENIED");

			verify(employeeRepository, never()).setTimesheetFrozen(any(), any());
			verify(emailService, never()).sendTimesheetUnfreezeNotification(any(), any());
		}

		@Test
		@DisplayName("rejects unblocking an employee who is not frozen")
		void rejectsUnblockingNonFrozenEmployee() {
			employee.setTimesheetFrozen(false);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));

			assertThatThrownBy(() -> service.unblockResource(MANAGER_ID, EMPLOYEE_ID))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("NOT_FROZEN");

			verify(employeeRepository, never()).setTimesheetFrozen(any(), any());
		}

		@Test
		@DisplayName("throws ResourceNotFoundException for unknown employee")
		void throwsForUnknownEmployee() {
			when(employeeRepository.findById(999)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> service.unblockResource(MANAGER_ID, 999))
					.isInstanceOf(ResourceNotFoundException.class);
		}

		@Test
		@DisplayName("still completes unblock even if email send fails")
		void completesUnblockEvenIfEmailFails() {
			employee.setTimesheetFrozen(true);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));
			when(employeeRepository.findById(MANAGER_ID)).thenReturn(Optional.of(manager));
			org.mockito.Mockito.doThrow(new RuntimeException("SMTP down"))
					.when(emailService).sendTimesheetUnfreezeNotification(any(), any());

			// Should not throw despite email failure
			service.unblockResource(MANAGER_ID, EMPLOYEE_ID);

			verify(employeeRepository).setTimesheetFrozen(EMPLOYEE_ID, false);
		}
	}

	// ── Builder Helpers ───────────────────────────────────────────────────

	private Resource buildEmployee(int id, Integer managerId, boolean frozen) {
		Resource r = new Resource();
		r.setUserId(id);
		r.setFullName("Employee " + id);
		r.setEmail("emp" + id + "@test.com");
		r.setManagerId(managerId);
		r.setStatus(ResourceStatus.ALLOCATED);
		r.setActive(true);
		r.setTimesheetFrozen(frozen);
		if (frozen) {
			r.setFrozenAt(LocalDateTime.now().minusDays(1));
		}
		return r;
	}

	private Timesheet buildTimesheet(int id, int employeeId, LocalDate weekStart, int hours) {
		TimesheetEntry entry = new TimesheetEntry();
		entry.setEntryId(1);
		entry.setProjectId(PROJECT_ID);
		entry.setHoursLogged(hours);
		entry.setActivityTags(new ArrayList<>());

		Timesheet ts = new Timesheet();
		ts.setTimesheetId(id);
		ts.setUserId(employeeId);
		ts.setWeekStart(weekStart);
		ts.setTotalHours(hours);
		ts.setStatus(TimesheetStatus.SUBMITTED);
		ts.setSubmittedAt(LocalDateTime.now());
		ts.setEntries(List.of(entry));
		return ts;
	}

	private Allocation buildAllocation(int employeeId, int projectId) {
		Allocation a = new Allocation();
		a.setAllocationId(1);
		a.setUserId(employeeId);
		a.setProjectId(projectId);
		a.setUtilisationPercentage(100);
		a.setFromDate(LocalDate.now().minusMonths(1));
		a.setToDate(LocalDate.now().plusMonths(1));
		a.setActive(true);
		return a;
	}
}
