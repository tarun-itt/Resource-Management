package com.prm.domain.model;

import com.prm.domain.model.enums.TimesheetStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Domain model representing a weekly timesheet submitted by an employee.
 * Each timesheet contains entries for each project the employee
 * was allocated to during that week.
 */
public class Timesheet {

    private Integer timesheetId;
    /** user_id of the resource who submitted this timesheet. */
    private Integer userId;
    private LocalDate weekStart;
    private int totalHours;
    private TimesheetStatus status;
    private LocalDateTime submittedAt;
    private int reminderCount;
    private List<TimesheetEntry> entries = new ArrayList<>();

    public Timesheet() {
    }

    public Timesheet(Integer timesheetId, Integer userId, LocalDate weekStart,
                     int totalHours, TimesheetStatus status, LocalDateTime submittedAt) {
        this.timesheetId = timesheetId;
        this.userId = userId;
        this.weekStart = weekStart;
        this.totalHours = totalHours;
        this.status = status;
        this.submittedAt = submittedAt;
    }

    public Integer getTimesheetId() {
        return timesheetId;
    }

    public void setTimesheetId(Integer timesheetId) {
        this.timesheetId = timesheetId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    /** @deprecated use {@link #getUserId()} */
    @Deprecated
    public Integer getEmployeeId() {
        return userId;
    }

    /** @deprecated use {@link #setUserId(Integer)} */
    @Deprecated
    public void setEmployeeId(Integer id) {
        this.userId = id;
    }

    public LocalDate getWeekStart() {
        return weekStart;
    }

    public void setWeekStart(LocalDate weekStart) {
        this.weekStart = weekStart;
    }

    public int getTotalHours() {
        return totalHours;
    }

    public void setTotalHours(int totalHours) {
        this.totalHours = totalHours;
    }

    public TimesheetStatus getStatus() {
        return status;
    }

    public void setStatus(TimesheetStatus status) {
        this.status = status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public List<TimesheetEntry> getEntries() {
        return entries;
    }

    public void setEntries(List<TimesheetEntry> entries) {
        this.entries = entries;
    }

    public int getReminderCount() {
        return reminderCount;
    }

    public void setReminderCount(int reminderCount) {
        this.reminderCount = reminderCount;
    }
}
