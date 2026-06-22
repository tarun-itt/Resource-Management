package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.Timesheet;
import com.prm.domain.repository.TimesheetRepository;
import com.prm.infrastructure.persistence.jpa.TimesheetSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.TimesheetMapper;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain TimesheetRepository port.
 */
@Component
public class TimesheetRepositoryAdapter implements TimesheetRepository {

    private final TimesheetSpringDataRepository springDataRepository;

    public TimesheetRepositoryAdapter(TimesheetSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Timesheet save(Timesheet timesheet) {
        return TimesheetMapper.toDomain(
                springDataRepository.save(TimesheetMapper.toJpaEntity(timesheet)));
    }

    @Override
    public Optional<Timesheet> findById(Integer timesheetId) {
        return springDataRepository.findByIdWithEntries(timesheetId)
                .map(TimesheetMapper::toDomain);
    }

    @Override
    public List<Timesheet> findByUserId(Integer userId) {
        return springDataRepository.findByUserId(userId).stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Timesheet> findByUserIdAndWeekStart(Integer userId, LocalDate weekStart) {
        return springDataRepository.findByUserIdAndWeekStartWithEntries(userId, weekStart)
                .map(TimesheetMapper::toDomain);
    }

    @Override
    public List<Timesheet> findByManagerIdAndWeekStart(Integer managerId, LocalDate weekStart) {
        return springDataRepository.findByManagerIdAndWeekStart(managerId, weekStart).stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByUserIdAndWeekStart(Integer userId, LocalDate weekStart) {
        return springDataRepository.existsByUserIdAndWeekStart(userId, weekStart);
    }

    @Override
    public List<Timesheet> findByUserIdsAndWeekStart(List<Integer> userIds, LocalDate weekStart) {
        if (userIds.isEmpty()) {
            return new ArrayList<>();
        }
        return springDataRepository.findByUserIdInAndWeekStart(userIds, weekStart).stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Timesheet> findByUserIdSince(Integer userId, LocalDate since) {
        return springDataRepository.findByUserIdAndWeekStartGreaterThanEqual(userId, since).stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Timesheet> findByWeekStart(LocalDate weekStart) {
        return springDataRepository.findByWeekStart(weekStart).stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Timesheet> findMissedByWeekStartAndReminderCount(LocalDate weekStart, int reminderCount) {
        return springDataRepository
                .findMissedByWeekStartAndReminderCount(weekStart, reminderCount)
                .stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }
}
