package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.EmployeeSkill;
import com.prm.domain.repository.EmployeeSkillRepository;
import com.prm.infrastructure.persistence.entity.SkillJpaEntity;
import com.prm.infrastructure.persistence.entity.UserSkillJpaEntity;
import com.prm.infrastructure.persistence.jpa.SkillSpringDataRepository;
import com.prm.infrastructure.persistence.jpa.UserSkillSpringDataRepository;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain EmployeeSkillRepository port.
 * Operates on the user_skills table (replaces employee_skills).
 */
@Component
public class EmployeeSkillRepositoryAdapter implements EmployeeSkillRepository {

    private final UserSkillSpringDataRepository userSkillRepo;
    private final SkillSpringDataRepository skillRepo;

    public EmployeeSkillRepositoryAdapter(UserSkillSpringDataRepository userSkillRepo,
                                          SkillSpringDataRepository skillRepo) {
        this.userSkillRepo = userSkillRepo;
        this.skillRepo = skillRepo;
    }

    @Override
    public EmployeeSkill save(EmployeeSkill employeeSkill) {
        UserSkillJpaEntity jpa = toJpa(employeeSkill);
        UserSkillJpaEntity saved = userSkillRepo.save(jpa);
        return enrich(saved);
    }

    @Override
    public List<EmployeeSkill> findByUserId(Integer userId) {
        return userSkillRepo.findByUserIdAndIsActiveTrue(userId).stream()
                .map(this::enrich)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void softDeleteByUserIdAndSkillId(Integer userId, Integer skillId) {
        userSkillRepo.softDeleteByUserIdAndSkillId(userId, skillId);
    }

    @Override
    public boolean existsByUserIdAndSkillId(Integer userId, Integer skillId) {
        return userSkillRepo.existsByUserIdAndSkillIdAndIsActiveTrue(userId, skillId);
    }

    private UserSkillJpaEntity toJpa(EmployeeSkill es) {
        UserSkillJpaEntity jpa = new UserSkillJpaEntity();
        jpa.setUserId(es.getUserId());
        jpa.setSkillId(es.getSkillId());
        jpa.setProficiencyLevel(es.getProficiencyLevel().name());
        jpa.setActive(es.isActive());
        return jpa;
    }

    private EmployeeSkill enrich(UserSkillJpaEntity jpa) {
        Optional<SkillJpaEntity> skill = skillRepo.findById(jpa.getSkillId());
        String name = skill.map(SkillJpaEntity::getName).orElse("Unknown");
        String category = skill.map(SkillJpaEntity::getCategory).orElse("OTHER");
        com.prm.domain.model.enums.ProficiencyLevel level;
        try {
            level = com.prm.domain.model.enums.ProficiencyLevel.valueOf(jpa.getProficiencyLevel());
        } catch (IllegalArgumentException e) {
            level = com.prm.domain.model.enums.ProficiencyLevel.BEGINNER;
        }
        EmployeeSkill es = new EmployeeSkill(jpa.getUserId(), jpa.getSkillId(), name, category, level);
        es.setActive(jpa.isActive());
        return es;
    }
}
