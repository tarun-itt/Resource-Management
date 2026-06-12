package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.Resource;
import com.prm.domain.model.enums.ResourceStatus;
import com.prm.domain.repository.ResourceRepository;
import com.prm.infrastructure.persistence.entity.DepartmentJpaEntity;
import com.prm.infrastructure.persistence.entity.ResourceProfileJpaEntity;
import com.prm.infrastructure.persistence.entity.UserJpaEntity;
import com.prm.infrastructure.persistence.jpa.DepartmentSpringDataRepository;
import com.prm.infrastructure.persistence.jpa.ResourceProfileSpringDataRepository;
import com.prm.infrastructure.persistence.jpa.UserSpringDataRepository;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of {@link ResourceRepository}.
 * Loads Resource domain objects from a JOIN of resource_profiles + users + departments.
 * Saves changes back to the appropriate tables.
 */
@Component
public class ResourceRepositoryAdapter implements ResourceRepository {

    private final ResourceProfileSpringDataRepository profileRepo;
    private final UserSpringDataRepository userRepo;
    private final DepartmentSpringDataRepository departmentRepo;

    public ResourceRepositoryAdapter(ResourceProfileSpringDataRepository profileRepo,
                                     UserSpringDataRepository userRepo,
                                     DepartmentSpringDataRepository departmentRepo) {
        this.profileRepo = profileRepo;
        this.userRepo = userRepo;
        this.departmentRepo = departmentRepo;
    }

    @Override
    public Resource save(Resource employee) {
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
        profile.setTimesheetFrozen(employee.isTimesheetFrozen());
        profile.setFrozenAt(employee.getFrozenAt());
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
    public Optional<Resource> findById(Integer userId) {
        return profileRepo.findById(userId)
                .flatMap(profile -> userRepo.findById(userId)
                        .map(user -> toEmployee(profile, user)));
    }

    @Override
    public List<Resource> findAll() {
        return profileRepo.findAll().stream()
                .flatMap(profile -> userRepo.findById(profile.getUserId())
                        .map(user -> toEmployee(profile, user)).stream())
                .collect(Collectors.toList());
    }

    @Override
    public List<Resource> findByStatus(ResourceStatus status) {
        return profileRepo.findByAvailabilityStatus(status.name()).stream()
                .flatMap(profile -> userRepo.findById(profile.getUserId())
                        .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                        .map(user -> toEmployee(profile, user)).stream())
                .collect(Collectors.toList());
    }

    @Override
    public List<Resource> findByDepartment(String departmentName) {
        return departmentRepo.findByNameIgnoreCase(departmentName)
                .map(dept -> userRepo.findAll().stream()
                        .filter(u -> dept.getId().equals(u.getDepartmentId()) && Boolean.TRUE.equals(u.getIsActive()))
                        .flatMap(u -> profileRepo.findById(u.getId())
                                .map(p -> toEmployee(p, u)).stream())
                        .collect(Collectors.toList()))
                .orElse(List.of());
    }

    @Override
    public List<Resource> findAllActive() {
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
    public List<Resource> findByManagerId(Integer managerId) {
        return profileRepo.findByManagerId(managerId).stream()
                .flatMap(profile -> userRepo.findById(profile.getUserId())
                        .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                        .map(user -> toEmployee(profile, user)).stream())
                .collect(Collectors.toList());
    }

    @Override
    public List<Resource> findFrozenByManagerId(Integer managerId) {
        return profileRepo.findByManagerIdAndTimesheetFrozenTrue(managerId).stream()
                .flatMap(profile -> userRepo.findById(profile.getUserId())
                        .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                        .map(user -> toEmployee(profile, user)).stream())
                .collect(Collectors.toList());
    }

    @Override
    public void setTimesheetFrozen(Integer userId, boolean frozen) {
        profileRepo.findById(userId).ifPresent(profile -> {
            profile.setTimesheetFrozen(frozen);
            profile.setFrozenAt(frozen ? java.time.LocalDateTime.now() : null);
            profileRepo.save(profile);
        });
    }

    // ── Private Helpers ───────────────────────────────────────────────

    private Resource toEmployee(ResourceProfileJpaEntity profile, UserJpaEntity user) {
        String departmentName = null;
        if (user.getDepartment() != null) {
            departmentName = user.getDepartment().getName();
        }
        ResourceStatus status;
        try {
            status = ResourceStatus.valueOf(profile.getAvailabilityStatus());
        } catch (IllegalArgumentException e) {
            status = ResourceStatus.BENCH;
        }
        Resource resource = new Resource(
                user.getId(),
                profile.getManagerId(),
                user.getFullName(),
                user.getEmail(),
                departmentName,
                user.getDesignation(),
                status,
                Boolean.TRUE.equals(user.getIsActive()));
        resource.setTimesheetFrozen(Boolean.TRUE.equals(profile.getTimesheetFrozen()));
        resource.setFrozenAt(profile.getFrozenAt());
        return resource;
    }
}
