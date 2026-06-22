package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.Timesheet;
import com.prm.domain.model.TimesheetEntry;
import com.prm.domain.model.enums.TimesheetStatus;
import com.prm.infrastructure.persistence.entity.TimesheetEntryJpaEntity;
import com.prm.infrastructure.persistence.entity.TimesheetJpaEntity;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Converts between domain Timesheet/TimesheetEntry models and their
 * JPA entities. Handles JSON serialisation of activity tags.
 */
public final class TimesheetMapper {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private TimesheetMapper() {
    }

    // ── Timesheet ───────────────────────────────────────────────

    public static Timesheet toDomain(TimesheetJpaEntity jpaEntity) {
        Timesheet timesheet = new Timesheet();
        timesheet.setTimesheetId(jpaEntity.getId());
        timesheet.setUserId(jpaEntity.getUserId());
        timesheet.setWeekStart(jpaEntity.getWeekStart());
        timesheet.setTotalHours(jpaEntity.getTotalHours());
        timesheet.setStatus(TimesheetStatus.valueOf(jpaEntity.getStatus()));
        timesheet.setSubmittedAt(jpaEntity.getSubmittedAt());
        timesheet.setReminderCount(jpaEntity.getReminderCount() != null ? jpaEntity.getReminderCount() : 0);

        List<TimesheetEntry> entries = jpaEntity.getEntries().stream()
                .map(TimesheetMapper::entryToDomain)
                .collect(Collectors.toList());
        timesheet.setEntries(entries);

        return timesheet;
    }

    public static TimesheetJpaEntity toJpaEntity(Timesheet domainModel) {
        TimesheetJpaEntity jpaEntity = new TimesheetJpaEntity();
        jpaEntity.setId(domainModel.getTimesheetId());
        jpaEntity.setUserId(domainModel.getUserId());
        jpaEntity.setWeekStart(domainModel.getWeekStart());
        jpaEntity.setTotalHours(domainModel.getTotalHours());
        jpaEntity.setStatus(domainModel.getStatus().name());
        jpaEntity.setSubmittedAt(domainModel.getSubmittedAt());
        jpaEntity.setReminderCount(domainModel.getReminderCount());

        List<TimesheetEntryJpaEntity> entryEntities = domainModel.getEntries().stream()
                .map(entry -> entryToJpaEntity(entry, jpaEntity))
                .collect(Collectors.toList());
        jpaEntity.setEntries(entryEntities);

        return jpaEntity;
    }

    // ── TimesheetEntry ──────────────────────────────────────────

    private static TimesheetEntry entryToDomain(TimesheetEntryJpaEntity jpaEntity) {
        TimesheetEntry entry = new TimesheetEntry();
        entry.setEntryId(jpaEntity.getId());
        entry.setTimesheetId(jpaEntity.getTimesheet().getId());
        entry.setProjectId(jpaEntity.getProjectId());
        entry.setHoursLogged(jpaEntity.getHoursLogged());
        entry.setActivityTags(deserializeActivityTags(jpaEntity.getActivityTagsJson()));
        return entry;
    }

    private static TimesheetEntryJpaEntity entryToJpaEntity(TimesheetEntry domainEntry,
                                                             TimesheetJpaEntity parentTimesheet) {
        TimesheetEntryJpaEntity jpaEntity = new TimesheetEntryJpaEntity();
        jpaEntity.setId(domainEntry.getEntryId());
        jpaEntity.setTimesheet(parentTimesheet);
        jpaEntity.setProjectId(domainEntry.getProjectId());
        jpaEntity.setHoursLogged(domainEntry.getHoursLogged());
        jpaEntity.setActivityTagsJson(serializeActivityTags(domainEntry.getActivityTags()));
        return jpaEntity;
    }

    // ── JSON helpers ────────────────────────────────────────────

    private static String serializeActivityTags(List<String> activityTags) {
        if (activityTags == null || activityTags.isEmpty()) {
            return "[]";
        }
        try {
            return JSON_MAPPER.writeValueAsString(activityTags);
        } catch (JsonProcessingException serializationError) {
            throw new RuntimeException("Failed to serialize activity tags", serializationError);
        }
    }

    private static List<String> deserializeActivityTags(String jsonString) {
        if (jsonString == null || jsonString.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return JSON_MAPPER.readValue(jsonString, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException deserializationError) {
            throw new RuntimeException("Failed to deserialize activity tags", deserializationError);
        }
    }
}
