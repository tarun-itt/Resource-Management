package com.prm.domain.repository;

import com.prm.domain.model.Allocation;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Port interface for Allocation storage operations.
 */
public interface AllocationRepository {

    Allocation save(Allocation allocation);

    Optional<Allocation> findById(Integer allocationId);

    List<Allocation> findActiveByUserId(Integer userId);

    List<Allocation> findActiveByProjectId(Integer projectId);

    List<Allocation> findAllActive();

    int calculateOverlappingUtilisation(Integer userId, LocalDate fromDate, LocalDate toDate);

    List<Allocation> findByUserIdOverlappingDates(Integer userId, LocalDate from, LocalDate to);

    List<Allocation> findAllActiveByDate(LocalDate date);
}
