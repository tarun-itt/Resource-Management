package com.prm.application.service;

import com.prm.domain.model.Milestone;
import com.prm.domain.model.Project;
import com.prm.domain.model.Resource;

import java.time.LocalDate;
import java.util.List;

/**
 * Port interface for outbound email notifications.
 *
 * Two categories of emails are sent by the PRM system:
 *
 * <h3>Notification 1 — Timesheet Reminder &amp; Account Freeze</h3>
 * <ul>
 *   <li><b>Reminder 1</b> — sent to the resource on the first working day after
 *       the timesheet submission deadline (Monday at 09:00).</li>
 *   <li><b>Reminder 2</b> — sent on the following working day (Tuesday at 09:00)
 *       when the timesheet is still not submitted.</li>
 *   <li><b>Freeze notification</b> — sent to both the resource and their reporting
 *       manager immediately after Reminder 2, informing them that timesheet
 *       create/submit access has been frozen.</li>
 *   <li><b>Unfreeze notification</b> — sent to the resource after the manager
 *       restores access.</li>
 * </ul>
 *
 * <h3>Notification 2 — Project At-Risk</h3>
 * <ul>
 *   <li>Sent to the project manager when the scheduler marks the project AT_RISK.
 *       Includes project details, health status, AI risk summary, and a list of
 *       available employees whose skills could help reduce the risk.</li>
 * </ul>
 */
public interface EmailService {

    /**
     * Send the first timesheet reminder to the resource.
     *
     * @param employee  the resource who missed the submission
     * @param weekStart the Monday of the week whose timesheet is missing
     */
    void sendTimesheetReminder1(Resource employee, LocalDate weekStart);

    /**
     * Send the second timesheet reminder to the resource.
     *
     * @param employee  the resource who missed the submission
     * @param weekStart the Monday of the week whose timesheet is missing
     */
    void sendTimesheetReminder2(Resource employee, LocalDate weekStart);

    /**
     * Notify both the resource and their reporting manager that timesheet access
     * has been frozen after two missed reminders.
     *
     * @param employee  the frozen resource
     * @param manager   the resource's reporting manager (receives a CC-style email)
     * @param weekStart the week whose timesheet triggered the freeze
     */
    void sendTimesheetFreezeNotification(Resource employee, Resource manager, LocalDate weekStart);

    /**
     * Notify the resource that their timesheet access has been restored by the manager.
     *
     * @param employee the previously frozen resource
     * @param manager  the manager who unblocked them
     */
    void sendTimesheetUnfreezeNotification(Resource employee, Resource manager);

    /**
     * Notify the project manager that their project has been marked AT_RISK.
     *
     * @param project        the at-risk project
     * @param manager        the project manager (email recipient)
     * @param milestones     key milestones for the project
     * @param aiRiskSummary  plain-English AI risk analysis
     * @param suggestedHelp  available employees whose skills could reduce the risk
     */
    void sendProjectAtRiskNotification(Project project, Resource manager,
                                       List<Milestone> milestones,
                                       String aiRiskSummary,
                                       List<Resource> suggestedHelp);
}
