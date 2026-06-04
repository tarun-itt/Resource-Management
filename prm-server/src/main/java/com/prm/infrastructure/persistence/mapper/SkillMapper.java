package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.Skill;
import com.prm.domain.model.enums.SkillCategory;
import com.prm.infrastructure.persistence.entity.SkillJpaEntity;

/**
 * Converts between the domain Skill model and the SkillJpaEntity.
 */
public final class SkillMapper {

    private SkillMapper() {
    }

    public static Skill toDomain(SkillJpaEntity jpaEntity) {
        Skill skill = new Skill();
        skill.setSkillId(jpaEntity.getId());
        skill.setName(jpaEntity.getName());
        skill.setCategory(SkillCategory.valueOf(jpaEntity.getCategory()));
        return skill;
    }

    public static SkillJpaEntity toJpaEntity(Skill domainModel) {
        SkillJpaEntity jpaEntity = new SkillJpaEntity();
        jpaEntity.setId(domainModel.getSkillId());
        jpaEntity.setName(domainModel.getName());
        jpaEntity.setCategory(domainModel.getCategory().name());
        return jpaEntity;
    }
}
