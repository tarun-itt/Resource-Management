package com.prm.application.service;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.PendingTimesheetReminder;
import com.prm.application.dto.SubmitTimesheetRequest;
import com.prm.application.dto.TimesheetEntryRequest;
import com.prm.application.dto.TimesheetResponse;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Resource;
import com.prm.domain.model.Project;
import com.prm.domain.model.SystemConfiguration;
import com.prm.domain.model.Timesheet;
import com.prm.domain.model.enums.ResourceStatus;
import com.prm.domain.model.enums.TimesheetStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.ResourceRepository;
import com.prm.domain.repository.ProjectRepository;
import com.prm.domain.repository.SystemConfigurationRepository;
import com.prm.domain.repository.TimesheetRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("EmployeeTimesheetService")
class ResourceTimesheetServiceTest {

	@Mock private ResourceRepository employeeRepository;
	@Mock private TimesheetRepository timesheetRepository;
	@Mock private AllocationRepository allocationRepository;
	@Mock private ProjectRepository projectRepository;
	@Mock private SystemConfigurationRepository configRepository;

	@InjectMocks
	private ResourceTimesheetService service;

	// Fixed test data constants
	private static final int EMPLOYEE_ID = 1;
	private static final int PROJECT_ID = 101;
	private static final int MAX_WEEKLY_HOURS = 40;
	private static final int ALLOCATION_PCT = 50;

	private Resource testEmployee;
	private Allocation testAllocation;
	private SystemConfiguration testConfig;

	// The most recent past Monday from the perspective of 2026-06-08
	private final LocalDate LAST_MONDAY = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
	private final LocalDate THIS_MONDAY = LocalDate.now().with(DayOfWeek.MONDAY);

	@BeforeEach
	void setUp() {
		testEmployee = new Resource();
		testEmployee.setUserId(EMPLOYEE_ID);
		testEmployee.setFullName("Ravi Kumar");
		testEmployee.setStatus(ResourceStatus.ALLOCATED);
		testEmployee.setActive(true);

		testAllocation = new Allocation();
		testAllocation.setAllocationId(10);
		testAllocation.setUserId(EMPLOYEE_ID);
		testAllocation.setProjectId(PROJECT_ID);
		testAllocation.setUtilisationPercentage(ALLOCATION_PCT);
		testAllocation.setFromDate(LocalDate.now().minusMonths(1));
		testAllocation.setToDate(LocalDate.now().plusMonths(3));
		testAllocation.setActive(true);

		testConfig = new SystemConfiguration();
		testConfig.setMaxWeeklyHours(MAX_WEEKLY_HOURS);
	}

	// ── submitTimesheet ──────────────────────────────────────────────────

	@Nested
	@DisplayName("submitTimesheet()")
	class SubmitTimesheet {

		@Test
		@DisplayName("saves timesheet when all inputs are valid")
		void savesTimesheetForValidInput() {
			SubmitTimesheetRequest request = buildRequest(LAST_MONDAY, PROJECT_ID, 18);
			Timesheet saved = buildSavedTimesheet(1, EMPLOYEE_ID, LAST_MONDAY, 18);

			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(false);
			when(allocationRepository.findByUserIdOverlappingDates(
					eq(EMPLOYEE_ID), any(), any())).thenReturn(List.of(testAllocation));
			when(timesheetRepository.save(any())).thenReturn(saved);
			when(projectRepository.findById(PROJECT_ID))
					.thenReturn(Optional.of(buildProject(PROJECT_ID, "Alpha Portal")));

			TimesheetResponse response = service.submitTimesheet(EMPLOYEE_ID, request);

			assertThat(response.getEmployeeId()).isEqualTo(EMPLOYEE_ID);
			assertThat(response.getStatus()).isEqualTo("SUBMITTED");
			assertThat(response.getTotalHours()).isEqualTo(18);
			verify(timesheetRepository).save(any(Timesheet.class));
		}

		@Test
		@DisplayName("saves correct total hours across multiple projects")
		void calculatesTotalHoursAcrossProjects() {
			int project2Id = 202;
			Allocation allocation2 = buildAllocation(project2Id, 50);
			SubmitTimesheetRequest request = buildRequestMultiProject(
					LAST_MONDAY, PROJECT_ID, 16, project2Id, 14);

			Timesheet saved = buildSavedTimesheet(2, EMPLOYEE_ID, LAST_MONDAY, 30);

			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(false);
			when(allocationRepository.findByUserIdOverlappingDates(
					eq(EMPLOYEE_ID), any(), any())).thenReturn(List.of(testAllocation, allocation2));
			when(timesheetRepository.save(any())).thenReturn(saved);
			when(projectRepository.findById(anyInt())).thenReturn(Optional.empty());

			ArgumentCaptor<Timesheet> timesheetCaptor = ArgumentCaptor.forClass(Timesheet.class);
			service.submitTimesheet(EMPLOYEE_ID, request);
			verify(timesheetRepository).save(timesheetCaptor.capture());

			assertThat(timesheetCaptor.getValue().getTotalHours()).isEqualTo(30);
			assertThat(timesheetCaptor.getValue().getEntries()).hasSize(2);
		}

		@Test
		@DisplayName("rejects week start that is not a Monday")
		void rejectsNonMondayWeekStart() {
			SubmitTimesheetRequest request = buildRequest(LocalDate.of(2026, 6, 3), PROJECT_ID, 10);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));

			assertThatThrownBy(() -> service.submitTimesheet(EMPLOYEE_ID, request))
					.isInstanceOf(BusinessRuleViolationException.class)
					.hasMessageContaining("Monday")
					.extracting("ruleCode").isEqualTo("INVALID_WEEK_START");
		}

		@Test
		@DisplayName("rejects a future week start")
		void rejectsFutureWeekStart() {
			LocalDate futureMonday = THIS_MONDAY.plusWeeks(1);
			SubmitTimesheetRequest request = buildRequest(futureMonday, PROJECT_ID, 10);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));

			assertThatThrownBy(() -> service.submitTimesheet(EMPLOYEE_ID, request))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("FUTURE_WEEK");
		}

		@Test
		@DisplayName("rejects duplicate submission for the same week")
		void rejectsDuplicateSubmission() {
			SubmitTimesheetRequest request = buildRequest(LAST_MONDAY, PROJECT_ID, 10);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(true);

			assertThatThrownBy(() -> service.submitTimesheet(EMPLOYEE_ID, request))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("DUPLICATE_TIMESHEET");

			verify(timesheetRepository, never()).save(any());
		}

		@Test
		@DisplayName("rejects hours for a project the employee is not allocated to")
		void rejectsUnnallocatedProject() {
			int unallocatedProjectId = 999;
			SubmitTimesheetRequest request = buildRequest(LAST_MONDAY, unallocatedProjectId, 8);

			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(false);
			// Only testAllocation (PROJECT_ID=101) is returned — not 999
			when(allocationRepository.findByUserIdOverlappingDates(
					eq(EMPLOYEE_ID), any(), any())).thenReturn(List.of(testAllocation));

			assertThatThrownBy(() -> service.submitTimesheet(EMPLOYEE_ID, request))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("NOT_ALLOCATED");
		}

		@Test
		@DisplayName("rejects hours exceeding the per-project allocation cap")
		void rejectsHoursExceedingProjectCap() {
			// 50% allocation × 40 hrs = max 20 hrs; submitting 25 hrs should fail
			SubmitTimesheetRequest request = buildRequest(LAST_MONDAY, PROJECT_ID, 25);

			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(false);
			when(allocationRepository.findByUserIdOverlappingDates(
					eq(EMPLOYEE_ID), any(), any())).thenReturn(List.of(testAllocation));

			assertThatThrownBy(() -> service.submitTimesheet(EMPLOYEE_ID, request))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("HOURS_EXCEED_ALLOCATION");
		}

		@Test
		@DisplayName("rejects total hours exceeding the system weekly maximum")
		void rejectsTotalHoursExceedingWeeklyMax() {
			// Two 100% allocations — each allows 40 hrs (project cap not breached).
			// Submitting 22+22 = 44 hrs total exceeds the 40 hr weekly max.
			int project2Id = 202;
			Allocation fullAlloc1 = buildAllocation(PROJECT_ID, 100); // cap = 40 hrs each
			Allocation fullAlloc2 = buildAllocation(project2Id, 100);
			SubmitTimesheetRequest request = buildRequestMultiProject(
					LAST_MONDAY, PROJECT_ID, 22, project2Id, 22); // total = 44 > 40

			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(false);
			when(allocationRepository.findByUserIdOverlappingDates(
					eq(EMPLOYEE_ID), any(), any())).thenReturn(List.of(fullAlloc1, fullAlloc2));

			assertThatThrownBy(() -> service.submitTimesheet(EMPLOYEE_ID, request))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("TOTAL_HOURS_EXCEEDED");
		}

		@Test
		@DisplayName("defaults max weekly hours to 40 when configuration is absent")
		void defaultsToFortyHoursWhenConfigMissing() {
			// 50% of 40 hrs = 20 hrs max; logging 21 hrs should still fail
			SubmitTimesheetRequest request = buildRequest(LAST_MONDAY, PROJECT_ID, 21);

			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.empty());
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(false);
			when(allocationRepository.findByUserIdOverlappingDates(
					eq(EMPLOYEE_ID), any(), any())).thenReturn(List.of(testAllocation));

			assertThatThrownBy(() -> service.submitTimesheet(EMPLOYEE_ID, request))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("HOURS_EXCEED_ALLOCATION");
		}

		@Test
		@DisplayName("throws ResourceNotFoundException when employee does not exist")
		void throwsWhenEmployeeNotFound() {
			SubmitTimesheetRequest request = buildRequest(LAST_MONDAY, PROJECT_ID, 8);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> service.submitTimesheet(EMPLOYEE_ID, request))
					.isInstanceOf(ResourceNotFoundException.class);
		}

		@Test
		@DisplayName("rejects submission when employee timesheet access is frozen")
		void rejectsSubmitWhenFrozen() {
			testEmployee.setTimesheetFrozen(true);
			SubmitTimesheetRequest request = buildRequest(LAST_MONDAY, PROJECT_ID, 8);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));

			assertThatThrownBy(() -> service.submitTimesheet(EMPLOYEE_ID, request))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("TIMESHEET_ACCESS_FROZEN");

			verify(timesheetRepository, never()).save(any());
		}

		@Test
		@DisplayName("stores correct activity tags in the saved timesheet entry")
		void storesActivityTagsCorrectly() {
			TimesheetEntryRequest entry = new TimesheetEntryRequest();
			entry.setProjectId(PROJECT_ID);
			entry.setHoursLogged(15);
			entry.setActivityTags(List.of("Microservices", "WebSocket"));

			SubmitTimesheetRequest request = new SubmitTimesheetRequest();
			request.setWeekStart(LAST_MONDAY);
			request.setEntries(List.of(entry));

			Timesheet saved = buildSavedTimesheet(3, EMPLOYEE_ID, LAST_MONDAY, 15);

			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(configRepository.findConfiguration()).thenReturn(Optional.of(testConfig));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, LAST_MONDAY))
					.thenReturn(false);
			when(allocationRepository.findByUserIdOverlappingDates(
					eq(EMPLOYEE_ID), any(), any())).thenReturn(List.of(testAllocation));
			when(timesheetRepository.save(any())).thenReturn(saved);
			when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.empty());

			ArgumentCaptor<Timesheet> captor = ArgumentCaptor.forClass(Timesheet.class);
			service.submitTimesheet(EMPLOYEE_ID, request);
			verify(timesheetRepository).save(captor.capture());

			assertThat(captor.getValue().getEntries()).hasSize(1);
			assertThat(captor.getValue().getEntries().get(0).getActivityTags())
					.containsExactly("Microservices", "WebSocket");
		}
	}

	// ── getMyTimesheets ──────────────────────────────────────────────────

	@Nested
	@DisplayName("getMyTimesheets()")
	class GetMyTimesheets {

		@Test
		@DisplayName("returns all timesheets for the employee")
		void returnsAllTimesheets() {
			Timesheet ts1 = buildSavedTimesheet(1, EMPLOYEE_ID, LAST_MONDAY, 38);
			Timesheet ts2 = buildSavedTimesheet(2, EMPLOYEE_ID, LAST_MONDAY.minusWeeks(1), 40);

			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(timesheetRepository.findByUserId(EMPLOYEE_ID)).thenReturn(List.of(ts1, ts2));

			List<TimesheetResponse> result = service.getMyTimesheets(EMPLOYEE_ID);

			assertThat(result).hasSize(2);
			assertThat(result.get(0).getTimesheetId()).isEqualTo(1);
			assertThat(result.get(1).getTimesheetId()).isEqualTo(2);
		}

		@Test
		@DisplayName("returns empty list when employee has no timesheets")
		void returnsEmptyListForNoTimesheets() {
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(timesheetRepository.findByUserId(EMPLOYEE_ID)).thenReturn(new ArrayList<>());

			assertThat(service.getMyTimesheets(EMPLOYEE_ID)).isEmpty();
		}

		@Test
		@DisplayName("throws ResourceNotFoundException when employee does not exist")
		void throwsWhenEmployeeNotFound() {
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> service.getMyTimesheets(EMPLOYEE_ID))
					.isInstanceOf(ResourceNotFoundException.class);
		}
	}

	// ── getTimesheetDetail ────────────────────────────────────────────────

	@Nested
	@DisplayName("getTimesheetDetail()")
	class GetTimesheetDetail {

		@Test
		@DisplayName("returns the timesheet when it belongs to the employee")
		void returnsOwnTimesheet() {
			Timesheet ts = buildSavedTimesheet(5, EMPLOYEE_ID, LAST_MONDAY, 32);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(timesheetRepository.findById(5)).thenReturn(Optional.of(ts));

			TimesheetResponse result = service.getTimesheetDetail(EMPLOYEE_ID, 5);

			assertThat(result.getTimesheetId()).isEqualTo(5);
		}

		@Test
		@DisplayName("rejects access to another employee's timesheet")
		void rejectsCrossEmployeeAccess() {
			int otherEmployeeId = 99;
			Timesheet ts = buildSavedTimesheet(5, otherEmployeeId, LAST_MONDAY, 20);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(timesheetRepository.findById(5)).thenReturn(Optional.of(ts));

			assertThatThrownBy(() -> service.getTimesheetDetail(EMPLOYEE_ID, 5))
					.isInstanceOf(BusinessRuleViolationException.class)
					.extracting("ruleCode").isEqualTo("ACCESS_DENIED");
		}
	}

	// ── getMyAllocations ─────────────────────────────────────────────────

	@Nested
	@DisplayName("getMyAllocations()")
	class GetMyAllocations {

		@Test
		@DisplayName("returns enriched allocations with project names")
		void returnsAllocationWithProjectName() {
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(allocationRepository.findActiveByUserId(EMPLOYEE_ID))
					.thenReturn(List.of(testAllocation));
			when(projectRepository.findById(PROJECT_ID))
					.thenReturn(Optional.of(buildProject(PROJECT_ID, "Alpha Portal")));

			List<AllocationResponse> result = service.getMyAllocations(EMPLOYEE_ID);

			assertThat(result).hasSize(1);
			assertThat(result.get(0).getProjectName()).isEqualTo("Alpha Portal");
			assertThat(result.get(0).getUtilisationPercentage()).isEqualTo(ALLOCATION_PCT);
		}

		@Test
		@DisplayName("returns empty list when employee has no active allocations")
		void returnsEmptyListForBenchEmployee() {
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(allocationRepository.findActiveByUserId(EMPLOYEE_ID))
					.thenReturn(new ArrayList<>());

			assertThat(service.getMyAllocations(EMPLOYEE_ID)).isEmpty();
		}
	}

	// ── getPendingReminder ────────────────────────────────────────────────

	@Nested
	@DisplayName("getPendingReminder()")
	class GetPendingReminder {

		@Test
		@DisplayName("returns hasPending=true with last week's start when timesheet is missing")
		void returnsPendingWhenTimesheetMissing() {
			LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, lastWeekStart))
					.thenReturn(false);

			PendingTimesheetReminder reminder = service.getPendingReminder(EMPLOYEE_ID);

			assertThat(reminder.isHasPending()).isTrue();
			assertThat(reminder.getPendingWeekStart()).isEqualTo(lastWeekStart);
		}

		@Test
		@DisplayName("returns hasPending=false with null date when timesheet is submitted")
		void returnsNoPendingWhenTimesheetSubmitted() {
			LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, lastWeekStart))
					.thenReturn(true);

			PendingTimesheetReminder reminder = service.getPendingReminder(EMPLOYEE_ID);

			assertThat(reminder.isHasPending()).isFalse();
			assertThat(reminder.getPendingWeekStart()).isNull();
		}

		@Test
		@DisplayName("returns timesheetFrozen=true when employee access is frozen")
		void returnsTimesheetFrozenTrue() {
			LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
			testEmployee.setTimesheetFrozen(true);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, lastWeekStart))
					.thenReturn(false);

			PendingTimesheetReminder reminder = service.getPendingReminder(EMPLOYEE_ID);

			assertThat(reminder.isTimesheetFrozen()).isTrue();
		}

		@Test
		@DisplayName("returns timesheetFrozen=false when employee access is normal")
		void returnsTimesheetFrozenFalse() {
			LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
			testEmployee.setTimesheetFrozen(false);
			when(employeeRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(testEmployee));
			when(timesheetRepository.existsByUserIdAndWeekStart(EMPLOYEE_ID, lastWeekStart))
					.thenReturn(true);

			PendingTimesheetReminder reminder = service.getPendingReminder(EMPLOYEE_ID);

			assertThat(reminder.isTimesheetFrozen()).isFalse();
		}
	}

	// ── Builder Helpers ───────────────────────────────────────────────────

	private SubmitTimesheetRequest buildRequest(LocalDate weekStart, int projectId, int hours) {
		TimesheetEntryRequest entry = new TimesheetEntryRequest();
		entry.setProjectId(projectId);
		entry.setHoursLogged(hours);
		entry.setActivityTags(List.of("Backend API"));

		SubmitTimesheetRequest request = new SubmitTimesheetRequest();
		request.setWeekStart(weekStart);
		request.setEntries(List.of(entry));
		return request;
	}

	private SubmitTimesheetRequest buildRequestMultiProject(LocalDate weekStart,
			int project1Id, int hours1, int project2Id, int hours2) {
		TimesheetEntryRequest e1 = new TimesheetEntryRequest();
		e1.setProjectId(project1Id);
		e1.setHoursLogged(hours1);
		e1.setActivityTags(List.of("Backend"));

		TimesheetEntryRequest e2 = new TimesheetEntryRequest();
		e2.setProjectId(project2Id);
		e2.setHoursLogged(hours2);
		e2.setActivityTags(List.of("Frontend"));

		SubmitTimesheetRequest request = new SubmitTimesheetRequest();
		request.setWeekStart(weekStart);
		request.setEntries(List.of(e1, e2));
		return request;
	}

	private Timesheet buildSavedTimesheet(int id, int employeeId, LocalDate weekStart, int hours) {
		Timesheet ts = new Timesheet();
		ts.setTimesheetId(id);
		ts.setUserId(employeeId);
		ts.setWeekStart(weekStart);
		ts.setTotalHours(hours);
		ts.setStatus(TimesheetStatus.SUBMITTED);
		ts.setSubmittedAt(LocalDateTime.now());
		ts.setEntries(new ArrayList<>());
		return ts;
	}

	private Allocation buildAllocation(int projectId, int utilisationPct) {
		Allocation allocation = new Allocation();
		allocation.setAllocationId(projectId * 10);
		allocation.setUserId(EMPLOYEE_ID);
		allocation.setProjectId(projectId);
		allocation.setUtilisationPercentage(utilisationPct);
		allocation.setFromDate(LocalDate.now().minusMonths(1));
		allocation.setToDate(LocalDate.now().plusMonths(3));
		allocation.setActive(true);
		return allocation;
	}

	private Project buildProject(int projectId, String name) {
		Project project = new Project();
		project.setProjectId(projectId);
		project.setName(name);
		return project;
	}
}
