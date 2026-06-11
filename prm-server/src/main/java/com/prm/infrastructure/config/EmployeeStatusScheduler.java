package com.prm.infrastructure.config;

import com.prm.application.service.SystemConfigService;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Employee;
import com.prm.domain.model.Timesheet;
import com.prm.domain.model.enums.EmployeeStatus;
import com.prm.domain.model.enums.TimesheetStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.EmployeeRepository;
import com.prm.domain.repository.TimesheetRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Background scheduler responsible for two periodic maintenance tasks:
 *
 * 1. {@link #recomputeEmployeeStatuses()} — Runs at an interval configured via
 *    Admin → System Configuration → Scheduler Interval. The interval is read
 *    fresh from the database after every execution, so Admin changes take effect
 *    at the next scheduled run without a server restart.
 *
 * 2. {@link #flagMissedTimesheets()} — Runs every Monday at 09:00 (fixed).
 *    For the most recently completed week (the preceding Mon–Sun), finds every
 *    employee who had at least one active allocation but did not submit a
 *    timesheet, and inserts a MISSED record so managers can see the gap on
 *    Screen 4.4.
 */
@Component
public class EmployeeStatusScheduler implements SchedulingConfigurer {

	private static final Logger logger = LoggerFactory.getLogger(EmployeeStatusScheduler.class);

	private final EmployeeRepository employeeRepository;
	private final AllocationRepository allocationRepository;
	private final TimesheetRepository timesheetRepository;
	private final SystemConfigService systemConfigService;

	public EmployeeStatusScheduler(EmployeeRepository employeeRepository,
			AllocationRepository allocationRepository,
			TimesheetRepository timesheetRepository,
			SystemConfigService systemConfigService) {
		this.employeeRepository = employeeRepository;
		this.allocationRepository = allocationRepository;
		this.timesheetRepository = timesheetRepository;
		this.systemConfigService = systemConfigService;
	}

	// ── Dynamic Scheduling ───────────────────────────────────────────────

	/**
	 * Registers {@link #recomputeEmployeeStatuses()} as a trigger-based task.
	 * The trigger reads {@code scheduler_interval_hours} from the DB after every
	 * execution, so the interval is always up to date with whatever the Admin set.
	 */
	@Override
	public void configureTasks(ScheduledTaskRegistrar registrar) {
		registrar.addTriggerTask(
				this::recomputeEmployeeStatuses,
				triggerContext -> {
					int intervalHours = systemConfigService.getConfiguration()
							.getSchedulerIntervalHours();
					Instant base = triggerContext.lastCompletion() != null
							? triggerContext.lastCompletion()
							: Instant.now();
					return base.plus(Duration.ofHours(intervalHours));
				});
	}

	// ── Scheduled Tasks ──────────────────────────────────────────────────

	/**
	 * Recompute BENCH / ALLOCATED status for every active employee.
	 * Interval is dynamic — see {@link #configureTasks(ScheduledTaskRegistrar)}.
	 */
	public void recomputeEmployeeStatuses() {
		LocalDate today = LocalDate.now();
		logger.info("Scheduler: recomputing employee statuses for {}", today);

		Set<Integer> allocatedEmployeeIds = allocationRepository.findAllActiveByDate(today)
				.stream()
				.map(Allocation::getEmployeeId)
				.collect(Collectors.toSet());

		List<Employee> allActiveEmployees = employeeRepository.findAllActive();
		int updatedCount = 0;

		for (Employee employee : allActiveEmployees) {
			EmployeeStatus correctStatus = allocatedEmployeeIds.contains(employee.getEmployeeId())
					? EmployeeStatus.ALLOCATED
					: EmployeeStatus.BENCH;

			if (employee.getStatus() != correctStatus) {
				employee.setStatus(correctStatus);
				employeeRepository.save(employee);
				updatedCount++;
			}
		}
		logger.info("Scheduler: updated {} employee status(es)", updatedCount);
	}

	/**
	 * Flag missed timesheets for the previous week.
	 * Runs every Monday at 09:00 to process the week that just ended (Mon–Sun).
	 */
	@Scheduled(cron = "0 0 9 * * MON")
	public void flagMissedTimesheets() {
		LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
		LocalDate lastWeekEnd = lastWeekStart.plusDays(6);
		logger.info("Scheduler: flagging missed timesheets for week {}", lastWeekStart);

		List<Allocation> activeAllocations = allocationRepository
				.findAllActiveByDate(lastWeekStart.plusDays(3));

		Set<Integer> employeesWhoSubmitted = timesheetRepository.findByWeekStart(lastWeekStart)
				.stream()
				.map(Timesheet::getEmployeeId)
				.collect(Collectors.toSet());

		Set<Integer> allocatedEmployeeIds = activeAllocations.stream()
				.map(Allocation::getEmployeeId)
				.collect(Collectors.toSet());

		List<Timesheet> missedTimesheets = new ArrayList<>();
		for (Integer employeeId : allocatedEmployeeIds) {
			if (!employeesWhoSubmitted.contains(employeeId)) {
				missedTimesheets.add(buildMissedTimesheet(employeeId, lastWeekStart));
			}
		}

		for (Timesheet missed : missedTimesheets) {
			timesheetRepository.save(missed);
		}
		logger.info("Scheduler: created {} missed timesheet record(s) for week {}", missedTimesheets.size(), lastWeekStart);
	}

	// ── Private Helpers ──────────────────────────────────────────────────

	private Timesheet buildMissedTimesheet(Integer employeeId, LocalDate weekStart) {
		Timesheet timesheet = new Timesheet();
		timesheet.setEmployeeId(employeeId);
		timesheet.setWeekStart(weekStart);
		timesheet.setTotalHours(0);
		timesheet.setStatus(TimesheetStatus.MISSED);
		timesheet.setSubmittedAt(LocalDateTime.now());
		timesheet.setEntries(new ArrayList<>());
		return timesheet;
	}
}
