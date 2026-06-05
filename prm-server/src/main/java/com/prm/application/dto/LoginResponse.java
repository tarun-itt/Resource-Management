package com.prm.application.dto;

/**
 * Response body returned after a successful login.
 */
public class LoginResponse {

    private String token;
    private Integer userId;
    private String username;
    private String fullName;
    private String role;
    private boolean forcePasswordChange;

    public LoginResponse() {
    }

    public LoginResponse(String token, Integer userId, String username,
                         String fullName, String role, boolean forcePasswordChange) {
        this.token = token;
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.forcePasswordChange = forcePasswordChange;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isForcePasswordChange() {
        return forcePasswordChange;
    }

    public void setForcePasswordChange(boolean forcePasswordChange) {
        this.forcePasswordChange = forcePasswordChange;
    }
}
