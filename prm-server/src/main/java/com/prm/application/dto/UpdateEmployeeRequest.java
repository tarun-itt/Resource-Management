package com.prm.application.dto;

/**
 * Request body for updating an employee profile.
 * All fields are optional — only non-null values are applied.
 */
public class UpdateEmployeeRequest {

    private String fullName;
    private String email;
    private String department;
    private String designation;

    public UpdateEmployeeRequest() {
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
}
