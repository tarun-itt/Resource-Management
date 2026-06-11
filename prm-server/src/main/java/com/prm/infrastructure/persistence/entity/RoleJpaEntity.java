package com.prm.infrastructure.persistence.entity;

import jakarta.persistence.*;

/**
 * JPA entity mapped to the "roles" table.
 * Seeded values: ADMIN, MANAGER, EMPLOYEE.
 */
@Entity
@Table(name = "roles")
public class RoleJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 20)
    private String name;

    // ── Getters and Setters ─────────────────────────────────────

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
