package com.prm.domain.model;

import com.prm.domain.model.enums.EmployeeStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Domain model representing an employee's work profile.
 * Linked to a User account via userId. Created separately by Admin
 * after the user account exists.
 */
public class Employee {

    private Integer employeeId;
    private Integer userId;
    private Integer managerId;
    private String fullName;
    private String email;
    private String department;
    private String designation;
    private EmployeeStatus status;
    private boolean active;
    private List<EmployeeSkill> skills = new ArrayList<>();

    public Employee() {
    }

    public Employee(Integer employeeId, Integer userId, Integer managerId, String fullName, String email,
                    String department, String designation, EmployeeStatus status, boolean active) {
        this.employeeId = employeeId;
        this.userId = userId;
        this.managerId = managerId;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.designation = designation;
        this.status = status;
        this.active = active;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Integer employeeId) {
        this.employeeId = employeeId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getManagerId() {
        return managerId;
    }

    public void setManagerId(Integer managerId) {
        this.managerId = managerId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public EmployeeStatus getStatus() {
        return status;
    }

    public void setStatus(EmployeeStatus status) {
        this.status = status;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<EmployeeSkill> getSkills() {
        return skills;
    }

    public void setSkills(List<EmployeeSkill> skills) {
        this.skills = skills;
    }
}
