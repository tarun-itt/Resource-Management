package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.Allocation;
import com.prm.domain.repository.AllocationRepository;
import com.prm.infrastructure.persistence.jpa.AllocationSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.AllocationMapper;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain AllocationRepository port.
 */
@Component
public class AllocationRepositoryAdapter implements AllocationRepository {

    private final AllocationSpringDataRepository springDataRepository;

    public AllocationRepositoryAdapter(AllocationSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Allocation save(Allocation allocation) {
        return AllocationMapper.toDomain(
                springDataRepository.save(AllocationMapper.toJpaEntity(allocation)));
    }

    @Override
    public Optional<Allocation> findById(Integer allocationId) {
        return springDataRepository.findById(allocationId)
                .map(AllocationMapper::toDomain);
    }

    @Override
    public List<Allocation> findActiveByEmployeeId(Integer employeeId) {
        return springDataRepository.findByEmployeeIdAndIsActiveTrue(employeeId).stream()
                .map(AllocationMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Allocation> findActiveByProjectId(Integer projectId) {
        return springDataRepository.findByProjectIdAndIsActiveTrue(projectId).stream()
                .map(AllocationMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Allocation> findAllActive() {
        return springDataRepository.findByIsActiveTrue().stream()
                .map(AllocationMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public int calculateOverlappingUtilisation(Integer employeeId, LocalDate fromDate, LocalDate toDate) {
        Integer result = springDataRepository.sumOverlappingUtilisation(employeeId, fromDate, toDate);
        return (result != null) ? result : 0;
    }

    @Override
    public List<Allocation> findByEmployeeIdOverlappingDates(Integer employeeId, LocalDate from, LocalDate to) {
        return springDataRepository.findByEmployeeIdAndDateRange(employeeId, from, to).stream()
                .map(AllocationMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Allocation> findAllActiveByDate(LocalDate date) {
        return springDataRepository.findAllActiveOnDate(date).stream()
                .map(AllocationMapper::toDomain)
                .collect(Collectors.toList());
    }
}
