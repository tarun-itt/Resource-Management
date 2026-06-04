package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.Employee;
import com.prm.domain.model.enums.EmployeeStatus;
import com.prm.infrastructure.persistence.entity.EmployeeJpaEntity;

/**
 * Converts between the domain Employee model and the EmployeeJpaEntity.
 */
public final class EmployeeMapper {

    private EmployeeMapper() {
    }

    public static Employee toDomain(EmployeeJpaEntity jpaEntity) {
        Employee employee = new Employee();
        employee.setEmployeeId(jpaEntity.getId());
        employee.setUserId(jpaEntity.getUserId());
        employee.setManagerId(jpaEntity.getManagerId());
        employee.setFullName(jpaEntity.getFullName());
        employee.setEmail(jpaEntity.getEmail());
        employee.setDepartment(jpaEntity.getDepartment());
        employee.setDesignation(jpaEntity.getDesignation());
        employee.setStatus(EmployeeStatus.valueOf(jpaEntity.getStatus()));
        employee.setActive(jpaEntity.getIsActive());
        return employee;
    }

    public static EmployeeJpaEntity toJpaEntity(Employee domainModel) {
        EmployeeJpaEntity jpaEntity = new EmployeeJpaEntity();
        jpaEntity.setId(domainModel.getEmployeeId());
        jpaEntity.setUserId(domainModel.getUserId());
        jpaEntity.setManagerId(domainModel.getManagerId());
        jpaEntity.setFullName(domainModel.getFullName());
        jpaEntity.setEmail(domainModel.getEmail());
        jpaEntity.setDepartment(domainModel.getDepartment());
        jpaEntity.setDesignation(domainModel.getDesignation());
        jpaEntity.setStatus(domainModel.getStatus().name());
        jpaEntity.setIsActive(domainModel.isActive());
        return jpaEntity;
    }
}
