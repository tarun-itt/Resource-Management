package com.prm.application.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request to add a skill to an employee's profile or update proficiency.
 * Maps to Screen 3.1.3 — Manage Skills.
 */
public class AssignSkillRequest {

    @NotBlank(message = "Skill name is required")
    private String skillName;

    @NotBlank(message = "Proficiency level is required")
    private String proficiencyLevel; // BEGINNER | INTERMEDIATE | ADVANCED

    /**
     * Optional skill category (BACKEND, FRONTEND, DEVOPS, QA, OTHER).
     * Only used when the skill is being created for the first time.
     * Defaults to OTHER if not supplied.
     */
    private String skillCategory;

    public AssignSkillRequest() {
    }

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public String getProficiencyLevel() {
        return proficiencyLevel;
    }

    public void setProficiencyLevel(String proficiencyLevel) {
        this.proficiencyLevel = proficiencyLevel;
    }

    public String getSkillCategory() {
        return skillCategory;
    }

    public void setSkillCategory(String skillCategory) {
        this.skillCategory = skillCategory;
    }
}
