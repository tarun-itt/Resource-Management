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
        return springDataRepository.findById(timesheetId)
                .map(TimesheetMapper::toDomain);
    }

    @Override
    public List<Timesheet> findByEmployeeId(Integer employeeId) {
        return springDataRepository.findByEmployeeId(employeeId).stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Timesheet> findByEmployeeIdAndWeekStart(Integer employeeId, LocalDate weekStart) {
        return springDataRepository.findByEmployeeIdAndWeekStartWithEntries(employeeId, weekStart)
                .map(TimesheetMapper::toDomain);
    }

    @Override
    public List<Timesheet> findByManagerIdAndWeekStart(Integer managerId, LocalDate weekStart) {
        return springDataRepository.findByManagerIdAndWeekStart(managerId, weekStart).stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByEmployeeIdAndWeekStart(Integer employeeId, LocalDate weekStart) {
        return springDataRepository.existsByEmployeeIdAndWeekStart(employeeId, weekStart);
    }

    @Override
    public List<Timesheet> findByEmployeeIdsAndWeekStart(List<Integer> employeeIds, LocalDate weekStart) {
        if (employeeIds.isEmpty()) {
            return new ArrayList<>();
        }
        return springDataRepository.findByEmployeeIdInAndWeekStart(employeeIds, weekStart).stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Timesheet> findByEmployeeIdSince(Integer employeeId, LocalDate since) {
        return springDataRepository.findByEmployeeIdAndWeekStartGreaterThanEqual(employeeId, since)
                .stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Timesheet> findByWeekStart(LocalDate weekStart) {
        return springDataRepository.findByWeekStart(weekStart).stream()
                .map(TimesheetMapper::toDomain)
                .collect(Collectors.toList());
    }
}
