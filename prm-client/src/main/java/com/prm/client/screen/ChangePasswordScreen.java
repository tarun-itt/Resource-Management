package com.prm.client.screen;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.Map;
import java.util.Scanner;

/**
 * Forced Password Change screen — shown immediately after first login.
 * Blocks navigation to any role menu until the user sets a new password.
 * Corresponds to the BRD "Forced Password Change Screen" (Screen 1 flow).
 */
public class ChangePasswordScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public ChangePasswordScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	/**
	 * Display the screen and block until the password is successfully changed.
	 */
	public void display() {
		boolean passwordChanged = false;

		while (!passwordChanged) {
			printHeader();

			String newPassword = readNewPassword();
			String confirmPassword = readConfirmPassword();

			if (!newPassword.equals(confirmPassword)) {
				System.out.println("\n✗ Passwords do not match. Please try again.");
				continue;
			}

			if (newPassword.isBlank()) {
				System.out.println("\n✗ Password cannot be blank.");
				continue;
			}

			ConsoleFormatter.printSeparator();
			System.out.print("[S] Save and Continue / [B] Back: ");
			String choice = consoleInput.nextLine().trim().toUpperCase();

			if ("S".equals(choice)) {
				passwordChanged = attemptPasswordChange(newPassword, confirmPassword);
			} else if ("B".equals(choice)) {
				System.out.println("\n⚠ Password change is required. You cannot skip this step.");
			} else {
				System.out.println("\n⚠ Invalid option. Type S to save.");
			}
		}
	}

	private void printHeader() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("CHANGE PASSWORD");
		ConsoleFormatter.printBoxLine("You must set a new password to continue.");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
	}

	private String readNewPassword() {
		System.out.print("New Password        : ");
		return readPasswordSecurely();
	}

	private String readConfirmPassword() {
		System.out.print("Confirm Password    : ");
		return readPasswordSecurely();
	}

	private String readPasswordSecurely() {
		if (System.console() != null) {
			char[] pwdChars = System.console().readPassword();
			return new String(pwdChars);
		} else {
			return consoleInput.nextLine().trim();
		}
	}

	@SuppressWarnings("unchecked")
	private boolean attemptPasswordChange(String newPassword, String confirmPassword) {
		Map<String, String> requestBody = Map.of(
				"newPassword", newPassword,
				"confirmPassword", confirmPassword);

		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/auth/change-password",
				requestBody,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			// Server returns a fresh JWT with forcePasswordChange=false.
			// Update the client token so the ForcePasswordChangeFilter does not
			// block subsequent requests.
			Map<String, Object> loginData = (Map<String, Object>) response.getBody().get("data");
			if (loginData != null) {
				String freshToken = (String) loginData.get("token");
				if (freshToken != null) {
					apiClient.setAuthenticationToken(freshToken);
				}
			}
			System.out.println("\nPassword updated. Welcome! ✓");
			return true;
		}

		System.out.println("\n✗ " + response.getErrorMessage());
		return false;
	}
}
