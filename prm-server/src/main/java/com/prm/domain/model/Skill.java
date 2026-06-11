package com.prm.domain.model;

import com.prm.domain.model.enums.SkillCategory;

/**
 * Domain model representing a skill that can be assigned to employees.
 * Skills are shared across employees (e.g., "Java" exists once,
 * but many employees can have it).
 */
public class Skill {

    private Integer skillId;
    private String name;
    private SkillCategory category;

    public Skill() {
    }

    public Skill(Integer skillId, String name, SkillCategory category) {
        this.skillId = skillId;
        this.name = name;
        this.category = category;
    }

    public Integer getSkillId() {
        return skillId;
    }

    public void setSkillId(Integer skillId) {
        this.skillId = skillId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public SkillCategory getCategory() {
        return category;
    }

    public void setCategory(SkillCategory category) {
        this.category = category;
    }
}
