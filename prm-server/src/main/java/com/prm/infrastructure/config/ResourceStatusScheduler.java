package com.prm.infrastructure.config;

import com.prm.application.service.AiService;
import com.prm.application.service.EmailService;
import com.prm.application.service.SystemConfigService;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Milestone;
import com.prm.domain.model.Project;
import com.prm.domain.model.Resource;
import com.prm.domain.model.Timesheet;
import com.prm.domain.model.enums.MilestoneStatus;
import com.prm.domain.model.enums.ProjectHealth;
import com.prm.domain.model.enums.ProjectStatus;
import com.prm.domain.model.enums.ResourceStatus;
import com.prm.domain.model.enums.TimesheetStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.MilestoneRepository;
import com.prm.domain.repository.ProjectRepository;
import com.prm.domain.repository.ResourceRepository;
import com.prm.domain.repository.TimesheetRepository;
import com.prm.domain.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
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
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Background scheduler responsible for periodic maintenance tasks:
 *
 * 1. {@link #recomputeEmployeeStatuses()} — Runs at a DB-configured interval.
 *    Updates BENCH / ALLOCATED status and checks project health (AT_RISK notifications).
 *
 * 2. {@link #flagMissedTimesheetsAndSendReminder1()} — Runs every Monday at 09:00.
 *    Creates MISSED records for the previous week and sends Reminder 1 to each
 *    employee who did not submit.
 *
 * 3. {@link #sendSecondReminderAndFreezeAccess()} — Runs every Tuesday at 09:00.
 *    For employees who still haven't submitted after Reminder 1, sends Reminder 2
 *    and freezes their timesheet create/submit access. Notifies both the employee
 *    and their reporting manager.
 */
@Component
public class ResourceStatusScheduler implements SchedulingConfigurer {

	private static final Logger logger = LoggerFactory.getLogger(ResourceStatusScheduler.class);

	private final ResourceRepository employeeRepository;
	private final UserRepository userRepository;
	private final AllocationRepository allocationRepository;
	private final TimesheetRepository timesheetRepository;
	private final ProjectRepository projectRepository;
	private final MilestoneRepository milestoneRepository;
	private final SystemConfigService systemConfigService;
	private final EmailService emailService;
	private final AiService aiService;

	public ResourceStatusScheduler(ResourceRepository employeeRepository,
			UserRepository userRepository,
			AllocationRepository allocationRepository,
			TimesheetRepository timesheetRepository,
			ProjectRepository projectRepository,
			MilestoneRepository milestoneRepository,
			SystemConfigService systemConfigService,
			EmailService emailService,
			@Lazy AiService aiService) {
		this.employeeRepository = employeeRepository;
		this.userRepository = userRepository;
		this.allocationRepository = allocationRepository;
		this.timesheetRepository = timesheetRepository;
		this.projectRepository = projectRepository;
		this.milestoneRepository = milestoneRepository;
		this.systemConfigService = systemConfigService;
		this.emailService = emailService;
		this.aiService = aiService;
	}

	// ── Dynamic Scheduling ───────────────────────────────────────────────

	/**
	 * Registers {@link #recomputeEmployeeStatuses()} as a trigger-based task.
	 * The trigger reads {@code scheduler_interval_hours} from the DB after every
	 * execution, so the interval is always up to date.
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
	 * Also triggers project health evaluation and at-risk email notifications.
	 */
	public void recomputeEmployeeStatuses() {
		LocalDate today = LocalDate.now();
		logger.info("Scheduler: recomputing employee statuses for {}", today);

		Set<Integer> allocatedEmployeeIds = allocationRepository.findAllActiveByDate(today)
				.stream()
				.map(Allocation::getUserId)
				.collect(Collectors.toSet());

		List<Resource> allActiveEmployees = employeeRepository.findAllActive();
		int updatedCount = 0;

		for (Resource employee : allActiveEmployees) {
			ResourceStatus correctStatus = allocatedEmployeeIds.contains(employee.getUserId())
					? ResourceStatus.ALLOCATED
					: ResourceStatus.BENCH;

			if (employee.getStatus() != correctStatus) {
				employee.setStatus(correctStatus);
				employeeRepository.save(employee);
				updatedCount++;
			}
		}
		logger.info("Scheduler: updated {} employee status(es)", updatedCount);

		// Also check for projects that became AT_RISK and need notification
		checkAndNotifyAtRiskProjects();
	}

	/**
	 * Flag missed timesheets for the previous week and send Reminder 1.
	 * Runs every Monday at 09:00 — the first working day after the Friday deadline.
	 *
	 * <p>For each employee who was allocated last week but did not submit:
	 * <ol>
	 *   <li>Create a MISSED timesheet record with reminder_count = 1.</li>
	 *   <li>Send Reminder 1 email.</li>
	 * </ol>
	 */
	@Scheduled(cron = "0 0 9 * * MON")
	public void flagMissedTimesheetsAndSendReminder1() {
		LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
		logger.info("Scheduler: flagging missed timesheets and sending Reminder 1 for week {}", lastWeekStart);

		List<Allocation> activeAllocations = allocationRepository
				.findAllActiveByDate(lastWeekStart.plusDays(3));

		Set<Integer> employeesWhoSubmitted = timesheetRepository.findByWeekStart(lastWeekStart)
				.stream()
				.filter(t -> t.getStatus() == TimesheetStatus.SUBMITTED)
				.map(Timesheet::getUserId)
				.collect(Collectors.toSet());

		Set<Integer> allocatedEmployeeIds = activeAllocations.stream()
				.map(Allocation::getUserId)
				.collect(Collectors.toSet());

		int created = 0;
		int reminded = 0;
		for (Integer employeeId : allocatedEmployeeIds) {
			if (employeesWhoSubmitted.contains(employeeId)) {
				continue;
			}
			// Check if a MISSED record already exists (idempotent)
			Optional<Timesheet> existing = timesheetRepository.findByUserIdAndWeekStart(employeeId, lastWeekStart);
			if (existing.isEmpty()) {
				Timesheet missed = buildMissedTimesheet(employeeId, lastWeekStart, 1);
				timesheetRepository.save(missed);
				created++;
			} else if (existing.get().getReminderCount() == 0) {
				Timesheet ts = existing.get();
				ts.setReminderCount(1);
				timesheetRepository.save(ts);
			}

			// Send Reminder 1 email
			employeeRepository.findById(employeeId).ifPresent(employee -> {
				try {
					emailService.sendTimesheetReminder1(employee, lastWeekStart);
				} catch (Exception e) {
					logger.warn("Failed to send Reminder 1 to employee {}: {}", employeeId, e.getMessage());
				}
			});
			reminded++;
		}
		logger.info("Scheduler: created {} missed timesheet record(s), sent {} Reminder 1 email(s) for week {}",
				created, reminded, lastWeekStart);
	}

	/**
	 * Send Reminder 2 and freeze timesheet access for employees who still have not
	 * submitted after Reminder 1.
	 * Runs every Tuesday at 09:00.
	 *
	 * <p>For each MISSED timesheet record with reminder_count = 1:
	 * <ol>
	 *   <li>Increment reminder_count to 2.</li>
	 *   <li>Send Reminder 2 email to the employee.</li>
	 *   <li>Set timesheet_frozen = true on resource_profiles.</li>
	 *   <li>Send freeze notification to both the employee and their reporting manager.</li>
	 * </ol>
	 */
	@Scheduled(cron = "0 0 9 * * TUE")
	public void sendSecondReminderAndFreezeAccess() {
		LocalDate lastWeekStart = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
		logger.info("Scheduler: sending Reminder 2 and freezing access for week {}", lastWeekStart);

		List<Timesheet> pending = timesheetRepository
				.findMissedByWeekStartAndReminderCount(lastWeekStart, 1);

		int frozen = 0;
		for (Timesheet ts : pending) {
			Integer employeeId = ts.getUserId();

			// Increment reminder count
			ts.setReminderCount(2);
			timesheetRepository.save(ts);

			Optional<Resource> employeeOpt = employeeRepository.findById(employeeId);
			if (employeeOpt.isEmpty()) {
				continue;
			}
			Resource employee = employeeOpt.get();

			// Send Reminder 2
			try {
				emailService.sendTimesheetReminder2(employee, lastWeekStart);
			} catch (Exception e) {
				logger.warn("Failed to send Reminder 2 to employee {}: {}", employeeId, e.getMessage());
			}

			// Freeze access
			employeeRepository.setTimesheetFrozen(employeeId, true);
			frozen++;

			// Notify employee and manager.
			// First try resource_profiles (employees); if not found, fall back to users table
			// so that managers who have no resource_profiles row are still resolved correctly.
			Resource manager = null;
			if (employee.getManagerId() != null) {
				manager = employeeRepository.findById(employee.getManagerId()).orElseGet(() ->
					userRepository.findById(employee.getManagerId())
						.map(u -> {
							Resource r = new Resource(
									u.getUserId(), null, u.getFullName(), u.getEmail(),
									null, null, null, u.isActive());
							return r;
						}).orElse(null)
				);
			}
			try {
				emailService.sendTimesheetFreezeNotification(employee, manager, lastWeekStart);
			} catch (Exception e) {
				logger.warn("Failed to send freeze notification for employee {}: {}", employeeId, e.getMessage());
			}
		}
		logger.info("Scheduler: froze {} employee(s) for week {}", frozen, lastWeekStart);
	}

	/**
	 * Evaluate the health of every ACTIVE project, update the health field,
	 * and send AT_RISK email notifications for newly at-risk projects.
	 *
	 * <p>Health rules:
	 * <ul>
	 *   <li><b>AT_RISK</b>  — any milestone overdue by {@literal >} 7 days, or an active
	 *       project with zero current allocations.</li>
	 *   <li><b>ATTENTION</b> — any milestone overdue by 1–7 days.</li>
	 *   <li><b>ON_TRACK</b> — no overdue milestones and at least one active allocation.</li>
	 * </ul>
	 *
	 * <p>When health transitions TO {@code AT_RISK} and {@code at_risk_notified_at} is null,
	 * an email is sent to the project manager and the field is set.
	 * When health transitions AWAY from {@code AT_RISK}, {@code at_risk_notified_at} is
	 * cleared so the next AT_RISK transition will trigger a fresh notification.
	 */
	private void checkAndNotifyAtRiskProjects() {
		LocalDate today = LocalDate.now();
		List<Project> activeProjects = projectRepository.findAll().stream()
				.filter(p -> p.getStatus() == ProjectStatus.ACTIVE)
				.collect(Collectors.toList());

		for (Project project : activeProjects) {
			ProjectHealth newHealth = evaluateProjectHealth(project, today);
			boolean healthChanged = project.getHealth() != newHealth;

			if (healthChanged) {
				project.setHealth(newHealth);
			}

			if (newHealth != ProjectHealth.AT_RISK && project.getAtRiskNotifiedAt() != null) {
				// Health recovered — clear the notification flag
				project.setAtRiskNotifiedAt(null);
				projectRepository.save(project);
			} else if (newHealth == ProjectHealth.AT_RISK && project.getAtRiskNotifiedAt() == null) {
				// Newly AT_RISK — save health, then send notification
				if (healthChanged) {
					projectRepository.save(project);
				}
				try {
					sendAtRiskNotification(project);
					project.setAtRiskNotifiedAt(LocalDateTime.now());
					projectRepository.save(project);
				} catch (Exception e) {
					logger.error("Failed to send AT_RISK notification for project {}: {}",
							project.getProjectId(), e.getMessage());
				}
			} else if (healthChanged) {
				projectRepository.save(project);
			}
		}
	}

	private ProjectHealth evaluateProjectHealth(Project project, LocalDate today) {
		List<Milestone> milestones = milestoneRepository.findByProjectId(project.getProjectId());
		List<Allocation> allocations = allocationRepository.findAllActiveByDate(today).stream()
				.filter(a -> project.getProjectId().equals(a.getProjectId()))
				.collect(Collectors.toList());

		boolean noAllocations = allocations.isEmpty();
		long maxOverdueDays = milestones.stream()
				.filter(m -> m.getStatus() != MilestoneStatus.DONE && m.getDueDate().isBefore(today))
				.mapToLong(m -> java.time.temporal.ChronoUnit.DAYS.between(m.getDueDate(), today))
				.max()
				.orElse(0L);

		if (maxOverdueDays > 7 || noAllocations) {
			return ProjectHealth.AT_RISK;
		} else if (maxOverdueDays > 0) {
			return ProjectHealth.ATTENTION;
		}
		return ProjectHealth.ON_TRACK;
	}

	private void sendAtRiskNotification(Project project) {
		if (project.getManagerId() == null) {
			logger.warn("Project {} has no manager — skipping AT_RISK notification", project.getProjectId());
			return;
		}

		Optional<Resource> managerOpt = employeeRepository.findById(project.getManagerId());
		if (managerOpt.isEmpty()) {
			logger.warn("Manager {} for project {} not found — skipping AT_RISK notification",
					project.getManagerId(), project.getProjectId());
			return;
		}
		Resource manager = managerOpt.get();

		List<Milestone> milestones = milestoneRepository.findByProjectId(project.getProjectId());

		// Generate AI risk summary; pass manager ID since riskSummary checks project ownership
		String aiRiskSummary;
		try {
			aiRiskSummary = aiService.riskSummary(project.getManagerId(), project.getProjectId());
		} catch (Exception e) {
			logger.warn("AI risk summary unavailable for project {}: {}", project.getProjectId(), e.getMessage());
			aiRiskSummary = "AI risk analysis is temporarily unavailable. "
					+ "Please review the milestone status and risk flags in the PRM portal.";
		}

		// Find bench employees as suggested help
		List<Resource> suggestedHelp = employeeRepository.findByStatus(ResourceStatus.BENCH);

		emailService.sendProjectAtRiskNotification(project, manager, milestones, aiRiskSummary, suggestedHelp);
		logger.info("Sent AT_RISK notification for project {} to manager {}",
				project.getProjectId(), manager.getEmail());
	}

	// ── Private Helpers ──────────────────────────────────────────────────

	private Timesheet buildMissedTimesheet(Integer employeeId, LocalDate weekStart, int reminderCount) {
		Timesheet timesheet = new Timesheet();
		timesheet.setUserId(employeeId);
		timesheet.setWeekStart(weekStart);
		timesheet.setTotalHours(0);
		timesheet.setStatus(TimesheetStatus.MISSED);
		timesheet.setSubmittedAt(LocalDateTime.now());
		timesheet.setReminderCount(reminderCount);
		timesheet.setEntries(new ArrayList<>());
		return timesheet;
	}
}

