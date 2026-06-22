package com.prm.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA entity mapped to the "timesheets" database table.
 */
@Entity
@Table(name = "timesheets",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "week_start"}))
public class TimesheetJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** References users.id of the resource who submitted this timesheet. */
    @Column(name = "user_id", nullable = false)
    private Integer userId;

    @Column(name = "week_start", nullable = false)
    private LocalDate weekStart;

    @Column(name = "total_hours", nullable = false)
    private Integer totalHours;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "reminder_count", nullable = false)
    private Integer reminderCount = 0;

    @OneToMany(mappedBy = "timesheet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TimesheetEntryJpaEntity> entries = new ArrayList<>();

    // ── Getters and Setters ─────────────────────────────────────

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public LocalDate getWeekStart() {
        return weekStart;
    }

    public void setWeekStart(LocalDate weekStart) {
        this.weekStart = weekStart;
    }

    public Integer getTotalHours() {
        return totalHours;
    }

    public void setTotalHours(Integer totalHours) {
        this.totalHours = totalHours;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public List<TimesheetEntryJpaEntity> getEntries() {
        return entries;
    }

    public void setEntries(List<TimesheetEntryJpaEntity> entries) {
        this.entries = entries;
    }

    public Integer getReminderCount() {
        return reminderCount;
    }

    public void setReminderCount(Integer reminderCount) {
        this.reminderCount = reminderCount;
    }
}
