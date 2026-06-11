package com.prm.client.screen.admin;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 3.4 — Manage Users.
 * Hosts sub-screens: Create User, View All, Reset Password, Deactivate.
 */
public class ManageUsersScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public ManageUsersScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> createUser();
				case "2" -> viewAllUsers();
				case "3" -> resetPassword();
				case "4" -> deactivateUser();
				case "5" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	// ── Create User ────────────────────────────────────────────────

	private void createUser() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("CREATE USER ACCOUNT");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		Map<String, Object> body = new HashMap<>();
		body.put("fullName", readRequired("Full Name          : "));
		body.put("email", readRequired("Email              : "));
		body.put("username", readRequired("Username           : "));
		body.put("temporaryPassword", readRequired("Temporary Password : "));
		body.put("role", resolveRole(readRequired("Role (1)Admin (2)Manager (3)Employee: ")));

		ConsoleFormatter.printSeparator();
		System.out.print("[S] Save  [B] Back: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"S".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/admin/users",
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nAccount created. User must change password on first login. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	// ── View All Users ─────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewAllUsers() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/admin/users",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		List<Map<String, Object>> users = (List<Map<String, Object>>) response.getBody().get("data");
		printUserTable(users);

		System.out.print("\n[R] Reactivate user  [B] Back: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if ("R".equals(choice)) {
			reactivateUser();
		}
	}

	private void printUserTable(List<Map<String, Object>> users) {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("ALL USERS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.printf("%-6s %-20s %-12s %-8s%n", "ID", "Username", "Role", "Status");
		ConsoleFormatter.printSeparator();

		long active = 0;
		long inactive = 0;

		for (Map<String, Object> u : users) {
			boolean isActive = Boolean.TRUE.equals(u.get("active"));
			String statusLabel = isActive ? "Active" : "Inactive";
			System.out.printf("%-6s %-20s %-12s %-8s%n",
					u.get("userId"),
					u.get("username"),
					u.get("role"),
					statusLabel);
			if (isActive) {
				active++;
			} else {
				inactive++;
			}
		}

		ConsoleFormatter.printSeparator();
		System.out.printf("Total: %d   |   Active: %d   |   Inactive: %d%n",
				users.size(), active, inactive);
	}

	@SuppressWarnings("unchecked")
	private void reactivateUser() {
		System.out.print("\nEnter User ID to reactivate: ");
		String userId = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> getResponse = apiClient.get(
				"/api/admin/users/" + userId,
				new TypeReference<>() {});

		if (!getResponse.isSuccessful()) {
			System.out.println("\n✗ " + getResponse.getErrorMessage());
			return;
		}

		Map<String, Object> user = (Map<String, Object>) getResponse.getBody().get("data");
		System.out.println("\nUser: " + user.get("fullName") + " (" + user.get("role") + ") — currently Inactive");
		System.out.println("\nReactivate this account?");
		ConsoleFormatter.printSeparator();
		System.out.print("[Y] Yes  [B] Cancel: ");
		String confirm = consoleInput.nextLine().trim().toUpperCase();

		if (!"Y".equals(confirm)) {
			System.out.println("\nCancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> reactivateResponse = apiClient.put(
				"/api/admin/users/" + userId + "/reactivate",
				Map.of(),
				new TypeReference<>() {});

		if (reactivateResponse.isSuccessful()) {
			System.out.println("\nAccount reactivated. " + user.get("fullName") + " can now log in. ✓");
		} else {
			System.out.println("\n✗ " + reactivateResponse.getErrorMessage());
		}
	}

	// ── Reset Password ─────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void resetPassword() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("RESET USER PASSWORD");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.print("Enter User ID: ");
		String userId = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> getResponse = apiClient.get(
				"/api/admin/users/" + userId,
				new TypeReference<>() {});

		if (!getResponse.isSuccessful()) {
			System.out.println("\n✗ " + getResponse.getErrorMessage());
			return;
		}

		Map<String, Object> user = (Map<String, Object>) getResponse.getBody().get("data");
		System.out.println("\nUser found: " + user.get("fullName") + " (" + user.get("role") + ")");

		String newPassword = readRequired("\nNew Temporary Password: ");
		ConsoleFormatter.printSeparator();
		System.out.print("[S] Save  [B] Back: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"S".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		Map<String, String> body = Map.of("newTemporaryPassword", newPassword);
		ApiResponse<Map<String, Object>> resetResponse = apiClient.put(
				"/api/admin/users/" + userId + "/reset-password",
				body,
				new TypeReference<>() {});

		if (resetResponse.isSuccessful()) {
			System.out.println("\nPassword reset. User will be prompted to change it on next login. ✓");
		} else {
			System.out.println("\n✗ " + resetResponse.getErrorMessage());
		}
	}

	// ── Deactivate User ────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void deactivateUser() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("DEACTIVATE USER");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.print("Enter User ID: ");
		String userId = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> getResponse = apiClient.get(
				"/api/admin/users/" + userId,
				new TypeReference<>() {});

		if (!getResponse.isSuccessful()) {
			System.out.println("\n✗ " + getResponse.getErrorMessage());
			return;
		}

		Map<String, Object> user = (Map<String, Object>) getResponse.getBody().get("data");
		System.out.println("\nUser found: " + user.get("fullName") + " (" + user.get("role") + ")");
		System.out.println("Status     : " + (Boolean.TRUE.equals(user.get("active")) ? "Active" : "Inactive"));
		System.out.println("\nAre you sure you want to deactivate this account?");
		ConsoleFormatter.printSeparator();
		System.out.print("[Y] Yes, Deactivate  [B] Back: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"Y".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> deactivateResponse = apiClient.put(
				"/api/admin/users/" + userId + "/deactivate",
				Map.of(),
				new TypeReference<>() {});

		if (deactivateResponse.isSuccessful()) {
			System.out.println("\nUser deactivated. ✓");
		} else {
			System.out.println("\n✗ " + deactivateResponse.getErrorMessage());
		}
	}

	// ── Helpers ────────────────────────────────────────────────────

	private String readRequired(String prompt) {
		System.out.print(prompt);
		return consoleInput.nextLine().trim();
	}

	private String resolveRole(String choice) {
		return switch (choice) {
			case "2" -> "MANAGER";
			case "3" -> "EMPLOYEE";
			default -> "ADMIN";
		};
	}

	private void printMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MANAGE USERS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. Create User Account");
		System.out.println("2. View All Users");
		System.out.println("3. Reset User Password");
		System.out.println("4. Deactivate User");
		System.out.println("5. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}
}
