package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.Employee;
import com.prm.domain.model.enums.EmployeeStatus;
import com.prm.domain.repository.EmployeeRepository;
import com.prm.infrastructure.persistence.entity.EmployeeJpaEntity;
import com.prm.infrastructure.persistence.jpa.EmployeeSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.EmployeeMapper;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain EmployeeRepository port.
 */
@Component
public class EmployeeRepositoryAdapter implements EmployeeRepository {

    private final EmployeeSpringDataRepository springDataRepository;

    public EmployeeRepositoryAdapter(EmployeeSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Employee save(Employee employee) {
        EmployeeJpaEntity jpaEntity = EmployeeMapper.toJpaEntity(employee);
        EmployeeJpaEntity savedEntity = springDataRepository.save(jpaEntity);
        return EmployeeMapper.toDomain(savedEntity);
    }

    @Override
    public Optional<Employee> findById(Integer employeeId) {
        return springDataRepository.findById(employeeId)
                .map(EmployeeMapper::toDomain);
    }

    @Override
    public Optional<Employee> findByUserId(Integer userId) {
        return springDataRepository.findByUserId(userId)
                .map(EmployeeMapper::toDomain);
    }

    @Override
    public List<Employee> findAll() {
        return springDataRepository.findAll().stream()
                .map(EmployeeMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Employee> findByStatus(EmployeeStatus status) {
        return springDataRepository.findByStatusAndIsActiveTrue(status.name()).stream()
                .map(EmployeeMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Employee> findByDepartment(String department) {
        return springDataRepository.findByDepartmentIgnoreCaseAndIsActiveTrue(department).stream()
                .map(EmployeeMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Employee> findAllActive() {
        return springDataRepository.findByIsActiveTrue().stream()
                .map(EmployeeMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByUserId(Integer userId) {
        return springDataRepository.existsByUserId(userId);
    }

    @Override
    public List<Employee> findByManagerId(Integer managerId) {
        return springDataRepository.findByManagerIdAndIsActiveTrue(managerId).stream()
                .map(EmployeeMapper::toDomain)
                .collect(Collectors.toList());
    }
}
