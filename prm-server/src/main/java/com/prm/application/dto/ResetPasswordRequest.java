package com.prm.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request body for Admin resetting another user's password.
 */
public class ResetPasswordRequest {

    @NotBlank(message = "New temporary password is required")
    @Pattern(regexp = "^(?=.*[A-Z])(?=.*\\d).{8,}$",
             message = "Password must be at least 8 characters with one uppercase letter and one number")
    private String newTemporaryPassword;

    public ResetPasswordRequest() {
    }

    public String getNewTemporaryPassword() {
        return newTemporaryPassword;
    }

    public void setNewTemporaryPassword(String newTemporaryPassword) {
        this.newTemporaryPassword = newTemporaryPassword;
    }
}
