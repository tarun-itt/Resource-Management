package com.prm.domain.model;

/**
 * Domain model for a department entry.
 * Departments are pre-configured by an Admin and referenced by users.
 */
public class Department {

    private Integer departmentId;
    private String name;

    public Department() {
    }

    public Department(Integer departmentId, String name) {
        this.departmentId = departmentId;
        this.name = name;
    }

    public Integer getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
