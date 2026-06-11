package com.prm.domain.model;

import com.prm.domain.model.enums.ProficiencyLevel;

/**
 * Domain model representing the association between an employee
 * and a skill, including the proficiency level.
 * This is the domain equivalent of the employee_skills join table.
 */
public class EmployeeSkill {

    /** user_id of the resource who has this skill (references users.id / user_skills.user_id). */
    private Integer userId;
    private Integer skillId;
    private String skillName;
    private String skillCategory;
    private ProficiencyLevel proficiencyLevel;
    private boolean active = true;

    public EmployeeSkill() {
    }

    public EmployeeSkill(Integer userId, Integer skillId, String skillName,
                         String skillCategory, ProficiencyLevel proficiencyLevel) {
        this.userId = userId;
        this.skillId = skillId;
        this.skillName = skillName;
        this.skillCategory = skillCategory;
        this.proficiencyLevel = proficiencyLevel;
        this.active = true;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    /** @deprecated use {@link #getUserId()} */
    @Deprecated
    public Integer getEmployeeId() {
        return userId;
    }

    /** @deprecated use {@link #setUserId(Integer)} */
    @Deprecated
    public void setEmployeeId(Integer id) {
        this.userId = id;
    }

    public Integer getSkillId() {
        return skillId;
    }

    public void setSkillId(Integer skillId) {
        this.skillId = skillId;
    }

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public String getSkillCategory() {
        return skillCategory;
    }

    public void setSkillCategory(String skillCategory) {
        this.skillCategory = skillCategory;
    }

    public ProficiencyLevel getProficiencyLevel() {
        return proficiencyLevel;
    }

    public void setProficiencyLevel(ProficiencyLevel proficiencyLevel) {
        this.proficiencyLevel = proficiencyLevel;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
