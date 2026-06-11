package com.prm.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

/**
 * JPA entity mapped to the "user_skills" table.
 * Replaces the old "employee_skills" table — references users.id directly.
 */
@Entity
@Table(name = "user_skills")
@IdClass(UserSkillJpaEntity.UserSkillId.class)
public class UserSkillJpaEntity {

    @Id
    @Column(name = "user_id")
    private Integer userId;

    @Id
    @Column(name = "skill_id")
    private Integer skillId;

    @Column(name = "proficiency_level", nullable = false, length = 20)
    private String proficiencyLevel;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    // ── Composite Key Class ─────────────────────────────────────

    public static class UserSkillId implements Serializable {

        private Integer userId;
        private Integer skillId;

        public UserSkillId() {
        }

        public UserSkillId(Integer userId, Integer skillId) {
            this.userId = userId;
            this.skillId = skillId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (other == null || getClass() != other.getClass()) return false;
            UserSkillId that = (UserSkillId) other;
            return Objects.equals(userId, that.userId)
                    && Objects.equals(skillId, that.skillId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, skillId);
        }
    }

    // ── Getters and Setters ─────────────────────────────────────

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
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

    public void setActive(boolean active) {
        isActive = active;
    }
}
