package com.prm.infrastructure.config;

import com.prm.application.service.AiService;
import com.prm.application.service.EmailService;
import com.prm.application.service.SystemConfigService;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Resource;
import com.prm.domain.model.Timesheet;
import com.prm.domain.model.enums.ResourceStatus;
import com.prm.domain.model.enums.TimesheetStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.MilestoneRepository;
import com.prm.domain.repository.ProjectRepository;
import com.prm.domain.repository.ResourceRepository;
import com.prm.domain.repository.TimesheetRepository;
import com.prm.domain.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmployeeStatusScheduler")
class ResourceStatusSchedulerTest {

	@Mock private ResourceRepository employeeRepository;
	@Mock private UserRepository userRepository;
	@Mock private AllocationRepository allocationRepository;
	@Mock private TimesheetRepository timesheetRepository;
	@Mock private ProjectRepository projectRepository;
	@Mock private MilestoneRepository milestoneRepository;
	@Mock private SystemConfigService systemConfigService;
	@Mock private EmailService emailService;
	@Mock private AiService aiService;

	@InjectMocks
	private ResourceStatusScheduler scheduler;

	private static final int EMPLOYEE_BENCH_ID = 1;
	private static final int EMPLOYEE_ALLOCATED_ID = 2;
	private static final int PROJECT_ID = 101;

	private Resource benchEmployee;
	private Resource allocatedEmployee;
	private Allocation activeAllocation;

	@BeforeEach
	void setUp() {
		benchEmployee = buildEmployee(EMPLOYEE_BENCH_ID, ResourceStatus.BENCH);
		allocatedEmployee = buildEmployee(EMPLOYEE_ALLOCATED_ID, ResourceStatus.ALLOCATED);

		activeAllocation = new Allocation();
		activeAllocation.setAllocationId(10);
		activeAllocation.setUserId(EMPLOYEE_ALLOCATED_ID);
		activeAllocation.setProjectId(PROJECT_ID);
		activeAllocation.setUtilisationPercentage(100);
		activeAllocation.setFromDate(LocalDate.now().minusMonths(1));
		activeAllocation.setToDate(LocalDate.now().plusMonths(1));
		activeAllocation.setActive(true);
	}

	// ── recomputeEmployeeStatuses ─────────────────────────────────────────

	@Nested
	@DisplayName("recomputeEmployeeStatuses()")
	class RecomputeStatuses {

		@Test
		@DisplayName("sets BENCH employee to ALLOCATED when they have an active allocation today")
		void setsAllocatedStatusForEmployeeWithAllocation() {
			// benchEmployee has no allocation, allocatedEmployee does
			// But let's test: benchEmployee SHOULD be ALLOCATED (because they have an allocation)
			activeAllocation.setUserId(EMPLOYEE_BENCH_ID);

			when(allocationRepository.findAllActiveByDate(any()))
					.thenReturn(List.of(activeAllocation));
			when(employeeRepository.findAllActive())
					.thenReturn(List.of(benchEmployee));
			when(projectRepository.findAll()).thenReturn(new ArrayList<>());

			scheduler.recomputeEmployeeStatuses();

			ArgumentCaptor<Resource> captor = ArgumentCaptor.forClass(Resource.class);
			verify(employeeRepository).save(captor.capture());
			assertThat(captor.getValue().getStatus()).isEqualTo(ResourceStatus.ALLOCATED);
		}

		@Test
		@DisplayName("sets ALLOCATED employee to BENCH when they have no active allocation today")
		void setsBenchStatusForEmployeeWithoutAllocation() {
			// allocatedEmployee has ALLOCATED status but no allocation today
			when(allocationRepository.findAllActiveByDate(any())).thenReturn(new ArrayList<>());
			when(employeeRepository.findAllActive()).thenReturn(List.of(allocatedEmployee));
			when(projectRepository.findAll()).thenReturn(new ArrayList<>());

			scheduler.recomputeEmployeeStatuses();

			ArgumentCaptor<Resource> captor = ArgumentCaptor.forClass(Resource.class);
			verify(employeeRepository).save(captor.capture());
			assertThat(captor.getValue().getStatus()).isEqualTo(ResourceStatus.BENCH);
		}

		@Test
		@DisplayName("does not save employee when status is already correct")
		void skipsEmployeeWhenStatusIsAlreadyCorrect() {
			// allocatedEmployee has ALLOCATED status and has an allocation — no change needed
			when(allocationRepository.findAllActiveByDate(any()))
					.thenReturn(List.of(activeAllocation));
			when(employeeRepository.findAllActive()).thenReturn(List.of(allocatedEmployee));
			when(projectRepository.findAll()).thenReturn(new ArrayList<>());

			scheduler.recomputeEmployeeStatuses();

			// Status was already ALLOCATED and allocation exists → no save
			verify(employeeRepository, never()).save(any());
		}

		@Test
		@DisplayName("updates exactly those employees whose status changed")
		void updatesOnlyChangedEmployees() {
			// benchEmployee should stay BENCH (no allocation)
			// allocatedEmployee already correct (has allocation)
			when(allocationRepository.findAllActiveByDate(any()))
					.thenReturn(List.of(activeAllocation)); // only allocatedEmployee covered
			when(employeeRepository.findAllActive())
					.thenReturn(List.of(benchEmployee, allocatedEmployee));
			when(projectRepository.findAll()).thenReturn(new ArrayList<>());

			scheduler.recomputeEmployeeStatuses();

			// benchEmployee: no allocation → already BENCH → no change
			// allocatedEmployee: has allocation → already ALLOCATED → no change
			verify(employeeRepository, never()).save(any());
		}

		@Test
		@DisplayName("handles empty employee list gracefully")
		void handlesEmptyEmployeeList() {
			when(allocationRepository.findAllActiveByDate(any())).thenReturn(new ArrayList<>());
			when(employeeRepository.findAllActive()).thenReturn(new ArrayList<>());
			when(projectRepository.findAll()).thenReturn(new ArrayList<>());

			scheduler.recomputeEmployeeStatuses();

			verify(employeeRepository, never()).save(any());
		}
	}

	// ── flagMissedTimesheetsAndSendReminder1 ──────────────────────────────

	@Nested
	@DisplayName("flagMissedTimesheetsAndSendReminder1()")
	class FlagMissedTimesheets {

		@Test
		@DisplayName("creates MISSED record for allocated employee who did not submit")
		void createsMissedRecordForMissingSubmission() {
			LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);

			when(allocationRepository.findAllActiveByDate(any()))
					.thenReturn(List.of(activeAllocation));
			when(timesheetRepository.findByWeekStart(lastWeekStart))
					.thenReturn(new ArrayList<>()); // nobody submitted
			when(timesheetRepository.findByUserIdAndWeekStart(eq(EMPLOYEE_ALLOCATED_ID), eq(lastWeekStart)))
					.thenReturn(Optional.empty());
			when(employeeRepository.findById(EMPLOYEE_ALLOCATED_ID))
					.thenReturn(Optional.of(allocatedEmployee));

			scheduler.flagMissedTimesheetsAndSendReminder1();

			ArgumentCaptor<Timesheet> captor = ArgumentCaptor.forClass(Timesheet.class);
			verify(timesheetRepository).save(captor.capture());

			Timesheet missed = captor.getValue();
			assertThat(missed.getUserId()).isEqualTo(EMPLOYEE_ALLOCATED_ID);
			assertThat(missed.getStatus()).isEqualTo(TimesheetStatus.MISSED);
			assertThat(missed.getTotalHours()).isZero();
			assertThat(missed.getEntries()).isEmpty();
			assertThat(missed.getWeekStart()).isEqualTo(lastWeekStart);
			assertThat(missed.getReminderCount()).isEqualTo(1);
		}

		@Test
		@DisplayName("does not create MISSED record when employee did submit")
		void doesNotCreateMissedRecordWhenSubmitted() {
			LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);

			Timesheet submittedTimesheet = new Timesheet();
			submittedTimesheet.setUserId(EMPLOYEE_ALLOCATED_ID);
			submittedTimesheet.setStatus(TimesheetStatus.SUBMITTED);

			when(allocationRepository.findAllActiveByDate(any()))
					.thenReturn(List.of(activeAllocation));
			when(timesheetRepository.findByWeekStart(lastWeekStart))
					.thenReturn(List.of(submittedTimesheet));

			scheduler.flagMissedTimesheetsAndSendReminder1();

			verify(timesheetRepository, never()).save(any());
		}

		@Test
		@DisplayName("creates MISSED records only for employees who did not submit")
		void createsMissedOnlyForAbsentEmployees() {
			LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);

			int employee3Id = 3;
			Resource employee3 = buildEmployee(employee3Id, ResourceStatus.ALLOCATED);
			Allocation allocation3 = new Allocation();
			allocation3.setAllocationId(30);
			allocation3.setUserId(employee3Id);
			allocation3.setProjectId(PROJECT_ID);
			allocation3.setUtilisationPercentage(50);
			allocation3.setFromDate(LocalDate.now().minusMonths(1));
			allocation3.setToDate(LocalDate.now().plusMonths(1));
			allocation3.setActive(true);

			// Employee 2 submitted, employee 3 did not
			Timesheet submittedTs = new Timesheet();
			submittedTs.setUserId(EMPLOYEE_ALLOCATED_ID);
			submittedTs.setStatus(TimesheetStatus.SUBMITTED);

			when(allocationRepository.findAllActiveByDate(any()))
					.thenReturn(List.of(activeAllocation, allocation3));
			when(timesheetRepository.findByWeekStart(lastWeekStart))
					.thenReturn(List.of(submittedTs));
			when(timesheetRepository.findByUserIdAndWeekStart(eq(employee3Id), eq(lastWeekStart)))
					.thenReturn(Optional.empty());
			when(employeeRepository.findById(employee3Id))
					.thenReturn(Optional.of(employee3));

			scheduler.flagMissedTimesheetsAndSendReminder1();

			ArgumentCaptor<Timesheet> captor = ArgumentCaptor.forClass(Timesheet.class);
			verify(timesheetRepository, times(1)).save(captor.capture());
			assertThat(captor.getValue().getUserId()).isEqualTo(employee3Id);
		}

		@Test
		@DisplayName("does nothing when no employees have allocations for last week")
		void doesNothingWhenNoAllocations() {
			LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);

			when(allocationRepository.findAllActiveByDate(any())).thenReturn(new ArrayList<>());
			when(timesheetRepository.findByWeekStart(lastWeekStart)).thenReturn(new ArrayList<>());

			scheduler.flagMissedTimesheetsAndSendReminder1();

			verify(timesheetRepository, never()).save(any());
		}

		@Test
		@DisplayName("uses last Monday as the week start for flagging")
		void usesLastMondayAsWeekStart() {
			LocalDate expectedWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);

			when(allocationRepository.findAllActiveByDate(any())).thenReturn(new ArrayList<>());
			when(timesheetRepository.findByWeekStart(expectedWeekStart)).thenReturn(new ArrayList<>());

			scheduler.flagMissedTimesheetsAndSendReminder1();

			verify(timesheetRepository).findByWeekStart(expectedWeekStart);
		}
	}

	// ── Builder Helpers ───────────────────────────────────────────────────

	private Resource buildEmployee(int employeeId, ResourceStatus status) {
		Resource employee = new Resource();
		employee.setUserId(employeeId);
		employee.setFullName("Employee " + employeeId);
		employee.setStatus(status);
		employee.setActive(true);
		return employee;
	}
}
