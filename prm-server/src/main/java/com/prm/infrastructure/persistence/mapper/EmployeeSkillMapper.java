package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.EmployeeSkill;
import com.prm.domain.model.enums.ProficiencyLevel;
import com.prm.infrastructure.persistence.entity.EmployeeSkillJpaEntity;

/**
 * Converts between the domain EmployeeSkill model and the EmployeeSkillJpaEntity.
 */
public final class EmployeeSkillMapper {

    private EmployeeSkillMapper() {
    }

    public static EmployeeSkill toDomain(EmployeeSkillJpaEntity jpaEntity,
                                          String skillName, String skillCategory) {
        EmployeeSkill employeeSkill = new EmployeeSkill();
        employeeSkill.setEmployeeId(jpaEntity.getEmployeeId());
        employeeSkill.setSkillId(jpaEntity.getSkillId());
        employeeSkill.setSkillName(skillName);
        employeeSkill.setSkillCategory(skillCategory);
        employeeSkill.setProficiencyLevel(ProficiencyLevel.valueOf(jpaEntity.getProficiencyLevel()));
        employeeSkill.setActive(jpaEntity.isActive());
        return employeeSkill;
    }

    public static EmployeeSkillJpaEntity toJpaEntity(EmployeeSkill domainModel) {
        EmployeeSkillJpaEntity jpaEntity = new EmployeeSkillJpaEntity();
        jpaEntity.setEmployeeId(domainModel.getEmployeeId());
        jpaEntity.setSkillId(domainModel.getSkillId());
        jpaEntity.setProficiencyLevel(domainModel.getProficiencyLevel().name());
        jpaEntity.setActive(domainModel.isActive());
        return jpaEntity;
    }
}
