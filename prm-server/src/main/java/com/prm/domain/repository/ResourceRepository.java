package com.prm.domain.repository;

import com.prm.domain.model.Resource;
import com.prm.domain.model.enums.ResourceStatus;

import java.util.List;
import java.util.Optional;

/**
 * Port interface for Employee (resource_profiles) storage operations.
 * The primary identifier is now the userId (users.id = resource_profiles.user_id).
 */
public interface ResourceRepository {

    Resource save(Resource employee);

    /**
     * Find the employee (resource profile) by their user ID.
     * This replaces the old findById(employeeId) since userId IS the identifier.
     */
    Optional<Resource> findById(Integer userId);

    List<Resource> findAll();

    List<Resource> findByStatus(ResourceStatus status);

    List<Resource> findByDepartment(String departmentName);

    List<Resource> findAllActive();

    boolean existsByUserId(Integer userId);

    List<Resource> findByManagerId(Integer managerId);

    /**
     * Find all resources under a manager whose timesheet has been frozen.
     * Used to show the manager a list of blocked team members.
     */
    List<Resource> findFrozenByManagerId(Integer managerId);

    /**
     * Set the timesheet_frozen flag for a single resource.
     * Passing {@code true} freezes; {@code false} unblocks.
     */
    void setTimesheetFrozen(Integer userId, boolean frozen);
}
