package com.prm.infrastructure.persistence.entity;

import jakarta.persistence.*;

/**
 * JPA entity mapped to the "timesheet_entries" database table.
 * Stores hours logged per project within a timesheet, along with
 * activity tags stored as a JSON string.
 */
@Entity
@Table(name = "timesheet_entries")
public class TimesheetEntryJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "timesheet_id", nullable = false)
    private TimesheetJpaEntity timesheet;

    @Column(name = "project_id", nullable = false)
    private Integer projectId;

    @Column(name = "hours_logged", nullable = false)
    private Integer hoursLogged;

    @Column(name = "activity_tags", columnDefinition = "TEXT")
    private String activityTagsJson;

    // ── Getters and Setters ─────────────────────────────────────

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public TimesheetJpaEntity getTimesheet() {
        return timesheet;
    }

    public void setTimesheet(TimesheetJpaEntity timesheet) {
        this.timesheet = timesheet;
    }

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }

    public Integer getHoursLogged() {
        return hoursLogged;
    }

    public void setHoursLogged(Integer hoursLogged) {
        this.hoursLogged = hoursLogged;
    }

    public String getActivityTagsJson() {
        return activityTagsJson;
    }

    public void setActivityTagsJson(String activityTagsJson) {
        this.activityTagsJson = activityTagsJson;
    }
}
