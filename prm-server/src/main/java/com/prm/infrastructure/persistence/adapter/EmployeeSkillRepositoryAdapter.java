package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.EmployeeSkill;
import com.prm.domain.repository.EmployeeSkillRepository;
import com.prm.infrastructure.persistence.entity.EmployeeSkillJpaEntity;
import com.prm.infrastructure.persistence.entity.SkillJpaEntity;
import com.prm.infrastructure.persistence.jpa.EmployeeSkillSpringDataRepository;
import com.prm.infrastructure.persistence.jpa.SkillSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.EmployeeSkillMapper;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain EmployeeSkillRepository port.
 * Enriches the join entity with skill name and category during domain mapping.
 */
@Component
public class EmployeeSkillRepositoryAdapter implements EmployeeSkillRepository {

    private final EmployeeSkillSpringDataRepository employeeSkillSpringData;
    private final SkillSpringDataRepository skillSpringData;

    public EmployeeSkillRepositoryAdapter(EmployeeSkillSpringDataRepository employeeSkillSpringData,
                                          SkillSpringDataRepository skillSpringData) {
        this.employeeSkillSpringData = employeeSkillSpringData;
        this.skillSpringData = skillSpringData;
    }

    @Override
    public EmployeeSkill save(EmployeeSkill employeeSkill) {
        EmployeeSkillJpaEntity jpaEntity = EmployeeSkillMapper.toJpaEntity(employeeSkill);
        EmployeeSkillJpaEntity savedEntity = employeeSkillSpringData.save(jpaEntity);
        return enrichWithSkillDetails(savedEntity);
    }

    @Override
    public List<EmployeeSkill> findByEmployeeId(Integer employeeId) {
        return employeeSkillSpringData.findByEmployeeIdAndIsActiveTrue(employeeId).stream()
                .map(this::enrichWithSkillDetails)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void softDeleteByEmployeeIdAndSkillId(Integer employeeId, Integer skillId) {
        employeeSkillSpringData.softDeleteByEmployeeIdAndSkillId(employeeId, skillId);
    }

    @Override
    public boolean existsByEmployeeIdAndSkillId(Integer employeeId, Integer skillId) {
        return employeeSkillSpringData.existsByEmployeeIdAndSkillIdAndIsActiveTrue(employeeId, skillId);
    }

    /**
     * Fetches the skill name and category from the skills table to populate
     * the domain model fields that the join entity doesn't carry.
     */
    private EmployeeSkill enrichWithSkillDetails(EmployeeSkillJpaEntity jpaEntity) {
        Optional<SkillJpaEntity> skillEntity = skillSpringData.findById(jpaEntity.getSkillId());
        String skillName = skillEntity.map(SkillJpaEntity::getName).orElse("Unknown");
        String skillCategory = skillEntity.map(SkillJpaEntity::getCategory).orElse("OTHER");
        return EmployeeSkillMapper.toDomain(jpaEntity, skillName, skillCategory);
    }
}
