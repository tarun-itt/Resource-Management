package com.prm.domain.repository;

import com.prm.domain.model.Employee;
import com.prm.domain.model.enums.EmployeeStatus;

import java.util.List;
import java.util.Optional;

/**
 * Port interface for Employee (resource_profiles) storage operations.
 * The primary identifier is now the userId (users.id = resource_profiles.user_id).
 */
public interface EmployeeRepository {

    Employee save(Employee employee);

    /**
     * Find the employee (resource profile) by their user ID.
     * This replaces the old findById(employeeId) since userId IS the identifier.
     */
    Optional<Employee> findById(Integer userId);

    List<Employee> findAll();

    List<Employee> findByStatus(EmployeeStatus status);

    List<Employee> findByDepartment(String departmentName);

    List<Employee> findAllActive();

    boolean existsByUserId(Integer userId);

    List<Employee> findByManagerId(Integer managerId);
}
