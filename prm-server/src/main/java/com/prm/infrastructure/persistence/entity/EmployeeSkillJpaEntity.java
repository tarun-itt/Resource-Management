package com.prm.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

/**
 * @deprecated Table 'employee_skills' was dropped in V4 migration. Retained for reference only.
 * Use {@link UserSkillJpaEntity} instead.
 */
// @Entity -- removed: employee_skills table was dropped in V4
@Table(name = "employee_skills")
@IdClass(EmployeeSkillJpaEntity.EmployeeSkillId.class)
public class EmployeeSkillJpaEntity {

    @Id
    @Column(name = "employee_id")
    private Integer employeeId;

    @Id
    @Column(name = "skill_id")
    private Integer skillId;

    @Column(name = "proficiency_level", nullable = false, length = 20)
    private String proficiencyLevel;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    // ── Composite Key Class ─────────────────────────────────────

    public static class EmployeeSkillId implements Serializable {

        private Integer employeeId;
        private Integer skillId;

        public EmployeeSkillId() {
        }

        public EmployeeSkillId(Integer employeeId, Integer skillId) {
            this.employeeId = employeeId;
            this.skillId = skillId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (other == null || getClass() != other.getClass()) return false;
            EmployeeSkillId that = (EmployeeSkillId) other;
            return Objects.equals(employeeId, that.employeeId)
                    && Objects.equals(skillId, that.skillId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(employeeId, skillId);
        }
    }

    // ── Getters and Setters ─────────────────────────────────────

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

    public String getProficiencyLevel() {
        return proficiencyLevel;
    }

    public void setProficiencyLevel(String proficiencyLevel) {
        this.proficiencyLevel = proficiencyLevel;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean isActive) {
        this.isActive = isActive;
    }
}
