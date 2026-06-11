package com.prm.domain.model;

import com.prm.domain.model.enums.ProficiencyLevel;

/**
 * Domain model representing the association between an employee
 * and a skill, including the proficiency level.
 * This is the domain equivalent of the employee_skills join table.
 */
public class EmployeeSkill {

    private Integer employeeId;
    private Integer skillId;
    private String skillName;
    private String skillCategory;
    private ProficiencyLevel proficiencyLevel;
    private boolean active = true;

    public EmployeeSkill() {
    }

    public EmployeeSkill(Integer employeeId, Integer skillId, String skillName,
                         String skillCategory, ProficiencyLevel proficiencyLevel) {
        this.employeeId = employeeId;
        this.skillId = skillId;
        this.skillName = skillName;
        this.skillCategory = skillCategory;
        this.proficiencyLevel = proficiencyLevel;
        this.active = true;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Integer employeeId) {
        this.employeeId = employeeId;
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
