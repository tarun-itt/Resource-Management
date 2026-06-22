package com.prm.infrastructure.email;

import com.prm.application.service.EmailService;
import com.prm.domain.model.Milestone;
import com.prm.domain.model.Project;
import com.prm.domain.model.Resource;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Spring Mail–backed implementation of {@link EmailService}.
 *
 * <p>Sends HTML emails for:
 * <ul>
 *   <li>Timesheet Reminder 1 and 2</li>
 *   <li>Timesheet Freeze notification (to resource and manager)</li>
 *   <li>Timesheet Unfreeze notification</li>
 *   <li>Project At-Risk notification</li>
 * </ul>
 *
 * <p>When the SMTP password is blank (local/dev environments), email sending is
 * skipped and only logged, so the application can run without a real mail server.
 */
@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final JavaMailSender mailSender;

    /**
     * The verified sender address shown in the From header.
     * For Mailjet: set prm.mail.from-address to a sender you verified at
     * https://app.mailjet.com/account/sender
     * Falls back to spring.mail.username when not set (works for Gmail but
     * NOT for Mailjet where username is the API key, not an email address).
     */
    @Value("${prm.mail.from-address:${spring.mail.username}}")
    private String fromAddress;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${prm.mail.from-name:PRM Tool}")
    private String fromName;

    public EmailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // ── Notification 1: Timesheet Reminders ─────────────────────────────────

    @Override
    public void sendTimesheetReminder1(Resource employee, LocalDate weekStart) {
        String subject = "[PRM] Timesheet Reminder: Week of " + weekStart.format(DATE_FMT);
        String body = buildReminder1Body(employee.getFullName(), weekStart);
        send(employee.getEmail(), subject, body);
    }

    @Override
    public void sendTimesheetReminder2(Resource employee, LocalDate weekStart) {
        String subject = "[PRM] FINAL Reminder: Timesheet overdue for week of " + weekStart.format(DATE_FMT);
        String body = buildReminder2Body(employee.getFullName(), weekStart);
        send(employee.getEmail(), subject, body);
    }

    @Override
    public void sendTimesheetFreezeNotification(Resource employee, Resource manager, LocalDate weekStart) {
        // Email to the employee
        String employeeSubject = "[PRM] Your timesheet access has been restricted";
        String employeeBody = buildFreezeBodyForEmployee(employee.getFullName(), weekStart,
                manager != null ? manager.getFullName() : "your reporting manager");
        send(employee.getEmail(), employeeSubject, employeeBody);

        // Email to the manager
        if (manager != null && manager.getEmail() != null) {
            String managerSubject = "[PRM] Team member " + employee.getFullName() + " timesheet access frozen";
            String managerBody = buildFreezeBodyForManager(manager.getFullName(), employee.getFullName(),
                    employee.getEmail(), weekStart);
            send(manager.getEmail(), managerSubject, managerBody);
        }
    }

    @Override
    public void sendTimesheetUnfreezeNotification(Resource employee, Resource manager) {
        String subject = "[PRM] Your timesheet access has been restored";
        String body = buildUnfreezeBody(employee.getFullName(),
                manager != null ? manager.getFullName() : "your reporting manager");
        send(employee.getEmail(), subject, body);
    }

    // ── Notification 2: Project At-Risk ──────────────────────────────────────

    @Override
    public void sendProjectAtRiskNotification(Project project, Resource manager,
                                               List<Milestone> milestones,
                                               String aiRiskSummary,
                                               List<Resource> suggestedHelp) {
        if (manager == null || manager.getEmail() == null) {
            log.warn("Skipping at-risk email for project {} — manager has no email address",
                    project.getProjectId());
            return;
        }
        String subject = "[PRM] Project At-Risk Alert: " + project.getName();
        String body = buildAtRiskBody(project, manager, milestones, aiRiskSummary, suggestedHelp);
        send(manager.getEmail(), subject, body);
    }

    // ── Internal send helper ─────────────────────────────────────────────────

    private void send(String to, String subject, String htmlBody) {
        if (to == null || to.isBlank()) {
            log.warn("Email skipped — recipient address is blank. Subject: {}", subject);
            return;
        }
        if (mailPassword == null || mailPassword.isBlank()) {
            // No SMTP credentials configured — log instead of attempting to send
            log.info("[EMAIL-STUB] To: {} | Subject: {} | (SMTP not configured — email not sent)", to, subject);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(new InternetAddress(fromAddress, fromName));
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Email sent to {} — {}", to, subject);
        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Failed to send email to {} — {}: {}", to, subject, e.getMessage());
        }
    }

    // ── Email body builders ──────────────────────────────────────────────────

    private String buildReminder1Body(String name, LocalDate weekStart) {
        return "<html><body style='font-family:sans-serif;'>"
                + "<p>Dear <strong>" + name + "</strong>,</p>"
                + "<p>This is a friendly reminder that your timesheet for the week of "
                + "<strong>" + weekStart.format(DATE_FMT) + "</strong> has not yet been submitted.</p>"
                + "<p>Please log in to the PRM portal and submit your timesheet as soon as possible.</p>"
                + "<p><strong>Note:</strong> If your timesheet is not submitted by end of tomorrow, "
                + "a second reminder will be sent and your access to create or submit timesheets "
                + "may be restricted.</p>"
                + "<br/><p>Regards,<br/>PRM Tool</p>"
                + "</body></html>";
    }

    private String buildReminder2Body(String name, LocalDate weekStart) {
        return "<html><body style='font-family:sans-serif;'>"
                + "<p>Dear <strong>" + name + "</strong>,</p>"
                + "<p>This is your <strong>FINAL reminder</strong> that your timesheet for the week of "
                + "<strong>" + weekStart.format(DATE_FMT) + "</strong> remains unsubmitted.</p>"
                + "<p>Your timesheet create/submit access will be <strong>frozen immediately</strong> "
                + "after this reminder. You will still be able to view your existing timesheets, "
                + "but you will not be able to create or submit new entries until your reporting "
                + "manager restores your access.</p>"
                + "<p>Please contact your reporting manager to discuss this.</p>"
                + "<br/><p>Regards,<br/>PRM Tool</p>"
                + "</body></html>";
    }

    private String buildFreezeBodyForEmployee(String name, LocalDate weekStart, String managerName) {
        return "<html><body style='font-family:sans-serif;'>"
                + "<p>Dear <strong>" + name + "</strong>,</p>"
                + "<p>Your timesheet for the week of <strong>" + weekStart.format(DATE_FMT)
                + "</strong> was not submitted despite two reminders.</p>"
                + "<p>As a result, your ability to <strong>create, update, or submit timesheets "
                + "has been temporarily frozen</strong>. You can still log in and view your existing records.</p>"
                + "<p>Please contact your reporting manager (<strong>" + managerName
                + "</strong>) to have your access restored once the issue is reviewed.</p>"
                + "<br/><p>Regards,<br/>PRM Tool</p>"
                + "</body></html>";
    }

    private String buildFreezeBodyForManager(String managerName, String employeeName,
                                              String employeeEmail, LocalDate weekStart) {
        return "<html><body style='font-family:sans-serif;'>"
                + "<p>Dear <strong>" + managerName + "</strong>,</p>"
                + "<p>This is to inform you that <strong>" + employeeName
                + "</strong> (" + employeeEmail + ") has not submitted their timesheet for the week of "
                + "<strong>" + weekStart.format(DATE_FMT) + "</strong> after two automated reminders.</p>"
                + "<p>Their timesheet create/submit access has been <strong>automatically frozen</strong>.</p>"
                + "<p>To restore their access after reviewing the situation, please use the "
                + "<em>Blocked Resources</em> screen in the PRM Manager portal and click "
                + "<strong>Unblock</strong> next to their name.</p>"
                + "<br/><p>Regards,<br/>PRM Tool</p>"
                + "</body></html>";
    }

    private String buildUnfreezeBody(String name, String managerName) {
        return "<html><body style='font-family:sans-serif;'>"
                + "<p>Dear <strong>" + name + "</strong>,</p>"
                + "<p>Your timesheet access has been <strong>restored</strong> by "
                + "<strong>" + managerName + "</strong>.</p>"
                + "<p>You can now log in and submit your pending timesheets.</p>"
                + "<br/><p>Regards,<br/>PRM Tool</p>"
                + "</body></html>";
    }

    private String buildAtRiskBody(Project project, Resource manager,
                                    List<Milestone> milestones,
                                    String aiRiskSummary,
                                    List<Resource> suggestedHelp) {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style='font-family:sans-serif;'>");
        sb.append("<p>Dear <strong>").append(manager.getFullName()).append("</strong>,</p>");
        sb.append("<p>The following project under your management has been flagged as "
                + "<strong style='color:red;'>AT RISK</strong>:</p>");

        // Project details
        sb.append("<table style='border-collapse:collapse;width:100%;max-width:600px;'>");
        sb.append("<tr><td style='padding:6px;font-weight:bold;'>Project Name</td>")
                .append("<td style='padding:6px;'>").append(escape(project.getName())).append("</td></tr>");
        sb.append("<tr><td style='padding:6px;font-weight:bold;'>Health Status</td>")
                .append("<td style='padding:6px;color:red;'>AT RISK</td></tr>");
        sb.append("<tr><td style='padding:6px;font-weight:bold;'>Start Date</td>")
                .append("<td style='padding:6px;'>").append(project.getStartDate().format(DATE_FMT)).append("</td></tr>");
        sb.append("<tr><td style='padding:6px;font-weight:bold;'>End Date</td>")
                .append("<td style='padding:6px;'>").append(project.getEndDate().format(DATE_FMT)).append("</td></tr>");
        sb.append("</table>");

        // Milestones
        if (!milestones.isEmpty()) {
            sb.append("<h3>Key Milestones</h3><ul>");
            for (Milestone m : milestones) {
                sb.append("<li><strong>").append(escape(m.getTitle())).append("</strong>")
                        .append(" — Due: ").append(m.getDueDate().format(DATE_FMT))
                        .append(" [").append(m.getStatus().name()).append("]")
                        .append("</li>");
            }
            sb.append("</ul>");
        }

        // AI Risk Summary
        sb.append("<h3>AI Risk Summary</h3>");
        sb.append("<p style='background:#fff3cd;padding:10px;border-left:4px solid #ffc107;'>")
                .append(aiRiskSummary.replace("\n", "<br/>"))
                .append("</p>");

        // Suggested help
        if (!suggestedHelp.isEmpty()) {
            sb.append("<h3>Suggested Available Resources</h3>");
            sb.append("<p>The following team members are available and may be able to help:</p><ul>");
            for (Resource r : suggestedHelp) {
                sb.append("<li><strong>").append(escape(r.getFullName())).append("</strong>")
                        .append(" (").append(nullSafe(r.getDesignation())).append(")")
                        .append("</li>");
            }
            sb.append("</ul>");
        }

        sb.append("<p>Please log in to the PRM portal to take action.</p>");
        sb.append("<br/><p>Regards,<br/>PRM Tool</p>");
        sb.append("</body></html>");
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String nullSafe(String s) {
        return s != null ? s : "";
    }
}
