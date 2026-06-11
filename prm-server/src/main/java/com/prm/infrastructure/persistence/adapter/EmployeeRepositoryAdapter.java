package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.Employee;
import com.prm.domain.model.enums.EmployeeStatus;
import com.prm.domain.repository.EmployeeRepository;
import com.prm.infrastructure.persistence.entity.DepartmentJpaEntity;
import com.prm.infrastructure.persistence.entity.ResourceProfileJpaEntity;
import com.prm.infrastructure.persistence.entity.UserJpaEntity;
import com.prm.infrastructure.persistence.jpa.DepartmentSpringDataRepository;
import com.prm.infrastructure.persistence.jpa.EmployeeSpringDataRepository;
import com.prm.infrastructure.persistence.jpa.UserSpringDataRepository;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of EmployeeRepository.
 * Loads Employee domain objects from a JOIN of resource_profiles + users + departments.
 * Saves changes back to the appropriate tables.
 */
@Component
public class EmployeeRepositoryAdapter implements EmployeeRepository {

    private final EmployeeSpringDataRepository profileRepo;
    private final UserSpringDataRepository userRepo;
    private final DepartmentSpringDataRepository departmentRepo;

    public EmployeeRepositoryAdapter(EmployeeSpringDataRepository profileRepo,
                                     UserSpringDataRepository userRepo,
                                     DepartmentSpringDataRepository departmentRepo) {
        this.profileRepo = profileRepo;
        this.userRepo = userRepo;
        this.departmentRepo = departmentRepo;
    }

    @Override
    public Employee save(Employee employee) {
        // 1. Update resource_profiles
        ResourceProfileJpaEntity profile = profileRepo.findById(employee.getUserId())
                .orElseGet(() -> {
                    ResourceProfileJpaEntity p = new ResourceProfileJpaEntity();
                    p.setUserId(employee.getUserId());
                    return p;
                });
        profile.setManagerId(employee.getManagerId());
        profile.setAvailabilityStatus(employee.getStatus() != null ? employee.getStatus().name() : "BENCH");
        profile.setAvailabilityUpdatedAt(LocalDateTime.now());
        profileRepo.save(profile);

        // 2. Update users table (identity + mutable fields)
        UserJpaEntity user = userRepo.findById(employee.getUserId())
                .orElseThrow(() -> new IllegalStateException(
                        "No user found for employee userId=" + employee.getUserId()));
        if (employee.getFullName() != null) user.setFullName(employee.getFullName());
        if (employee.getEmail() != null) user.setEmail(employee.getEmail());
        if (employee.getDesignation() != null) user.setDesignation(employee.getDesignation());
        if (employee.getDepartment() != null) {
            departmentRepo.findByNameIgnoreCase(employee.getDepartment())
                    .ifPresent(d -> user.setDepartmentId(d.getId()));
        }
        user.setIsActive(employee.isActive());
        userRepo.save(user);

        return toEmployee(profileRepo.findById(employee.getUserId()).orElseThrow(), userRepo.findById(employee.getUserId()).orElseThrow());
    }

    @Override
    public Optional<Employee> findById(Integer userId) {
        return profileRepo.findById(userId)
                .flatMap(profile -> userRepo.findById(userId)
                        .map(user -> toEmployee(profile, user)));
    }

    @Override
    public List<Employee> findAll() {
        return profileRepo.findAll().stream()
                .flatMap(profile -> userRepo.findById(profile.getUserId())
                        .map(user -> toEmployee(profile, user)).stream())
                .collect(Collectors.toList());
    }

    @Override
    public List<Employee> findByStatus(EmployeeStatus status) {
        return profileRepo.findByAvailabilityStatus(status.name()).stream()
                .flatMap(profile -> userRepo.findById(profile.getUserId())
                        .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                        .map(user -> toEmployee(profile, user)).stream())
                .collect(Collectors.toList());
    }

    @Override
    public List<Employee> findByDepartment(String departmentName) {
        return departmentRepo.findByNameIgnoreCase(departmentName)
                .map(dept -> userRepo.findAll().stream()
                        .filter(u -> dept.getId().equals(u.getDepartmentId()) && Boolean.TRUE.equals(u.getIsActive()))
                        .flatMap(u -> profileRepo.findById(u.getId())
                                .map(p -> toEmployee(p, u)).stream())
                        .collect(Collectors.toList()))
                .orElse(List.of());
    }

    @Override
    public List<Employee> findAllActive() {
        return profileRepo.findAll().stream()
                .flatMap(profile -> userRepo.findById(profile.getUserId())
                        .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                        .map(user -> toEmployee(profile, user)).stream())
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByUserId(Integer userId) {
        return profileRepo.existsById(userId);
    }

    @Override
    public List<Employee> findByManagerId(Integer managerId) {
        return profileRepo.findByManagerId(managerId).stream()
                .flatMap(profile -> userRepo.findById(profile.getUserId())
                        .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                        .map(user -> toEmployee(profile, user)).stream())
                .collect(Collectors.toList());
    }

    // ── Private Helpers ───────────────────────────────────────────────

    private Employee toEmployee(ResourceProfileJpaEntity profile, UserJpaEntity user) {
        String departmentName = null;
        if (user.getDepartment() != null) {
            departmentName = user.getDepartment().getName();
        }
        EmployeeStatus status;
        try {
            status = EmployeeStatus.valueOf(profile.getAvailabilityStatus());
        } catch (IllegalArgumentException e) {
            status = EmployeeStatus.BENCH;
        }
        return new Employee(
                user.getId(),
                profile.getManagerId(),
                user.getFullName(),
                user.getEmail(),
                departmentName,
                user.getDesignation(),
                status,
                Boolean.TRUE.equals(user.getIsActive()));
    }
}
