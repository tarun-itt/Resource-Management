package com.prm.domain.model.enums;

/**
 * Indicates the overall health of a project, computed by the
 * background scheduler based on milestone and timesheet data.
 */
public enum ProjectHealth {
    ON_TRACK,
    ATTENTION,
    AT_RISK
}
