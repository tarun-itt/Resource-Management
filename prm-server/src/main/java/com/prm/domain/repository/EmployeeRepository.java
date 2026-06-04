package com.prm.domain.repository;

import com.prm.domain.model.Employee;
import com.prm.domain.model.enums.EmployeeStatus;

import java.util.List;
import java.util.Optional;

/**
 * Port interface for Employee storage operations.
 */
public interface EmployeeRepository {

    Employee save(Employee employee);

    Optional<Employee> findById(Integer employeeId);

    /**
     * Find the employee profile linked to a specific user account.
     */
    Optional<Employee> findByUserId(Integer userId);

    List<Employee> findAll();

    /**
     * Find all active employees with a given status (BENCH or ALLOCATED).
     */
    List<Employee> findByStatus(EmployeeStatus status);

    /**
     * Find all active employees within a specific department.
     */
    List<Employee> findByDepartment(String department);

    /**
     * Find all active employees (not deactivated).
     */
    List<Employee> findAllActive();

    /**
     * Check whether an employee profile already exists for this user account.
     */
    boolean existsByUserId(Integer userId);

    /**
     * Find all active employees assigned to a specific manager.
     * This is used for the V4 team-scoped Manager views.
     */
    List<Employee> findByManagerId(Integer managerId);
}
