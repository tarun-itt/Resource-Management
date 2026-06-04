package com.prm.domain.model;

import java.util.List;

/**
 * Domain model representing a single line item within a timesheet.
 * Each entry records hours logged against one project, along with
 * activity tags that describe the type of work performed.
 *
 * Activity tags power the AI Skill Matcher by providing real
 * evidence of skill usage beyond the static profile.
 */
public class TimesheetEntry {

    private Integer entryId;
    private Integer timesheetId;
    private Integer projectId;
    private int hoursLogged;
    private List<String> activityTags;

    public TimesheetEntry() {
    }

    public TimesheetEntry(Integer entryId, Integer timesheetId, Integer projectId,
                          int hoursLogged, List<String> activityTags) {
        this.entryId = entryId;
        this.timesheetId = timesheetId;
        this.projectId = projectId;
        this.hoursLogged = hoursLogged;
        this.activityTags = activityTags;
    }

    public Integer getEntryId() {
        return entryId;
    }

    public void setEntryId(Integer entryId) {
        this.entryId = entryId;
    }

    public Integer getTimesheetId() {
        return timesheetId;
    }

    public void setTimesheetId(Integer timesheetId) {
        this.timesheetId = timesheetId;
    }

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }

    public int getHoursLogged() {
        return hoursLogged;
    }

    public void setHoursLogged(int hoursLogged) {
        this.hoursLogged = hoursLogged;
    }

    public List<String> getActivityTags() {
        return activityTags;
    }

    public void setActivityTags(List<String> activityTags) {
        this.activityTags = activityTags;
    }
}
