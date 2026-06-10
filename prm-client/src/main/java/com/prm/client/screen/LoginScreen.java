package com.prm.client.screen;

import com.prm.client.SessionContext;
import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.Map;
import java.util.Scanner;

/**
 * Screen 1 — Application Start / Login.
 * This is the first screen the user sees when the console application launches.
 */
public class LoginScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public LoginScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	/**
	 * Display the login menu and process user choices in a loop.
	 * Exits when the user selects Exit (option 2).
	 */
	public void display() {
		boolean applicationRunning = true;

		while (applicationRunning) {
			printWelcomeBanner();
			String selectedOption = consoleInput.nextLine().trim();

			switch (selectedOption) {
				case "1" -> handleLogin();
				case "2" -> {
					System.out.println("\nGoodbye!");
					applicationRunning = false;
				}
				default -> System.out.println("\n⚠ Invalid option. Please enter 1 or 2.\n");
			}
		}
	}

	private void printWelcomeBanner() {
		System.out.println();
		System.out.println("╔══════════════════════════════════════════════╗");
		System.out.println("║    PROJECT & RESOURCE MANAGEMENT TOOL        ║");
		System.out.println("║    Learn & Code — Final Project              ║");
		System.out.println("╚══════════════════════════════════════════════╝");
		System.out.println();
		System.out.println("1. Login");
		System.out.println("2. Exit");
		System.out.println();
		System.out.print("Enter option: ");
	}

	private void handleLogin() {
		System.out.print("\nUsername: ");
		String username = consoleInput.nextLine().trim();

		System.out.print("Password: ");
		String password = readPasswordSecurely();

		Map<String, String> credentials = Map.of(
				"username", username,
				"password", password);

		ApiResponse<Map<String, Object>> loginResponse = apiClient.post(
				"/api/auth/login",
				credentials,
				new TypeReference<>() {});

		if (loginResponse.isSuccessful()) {
			handleSuccessfulLogin(loginResponse.getBody());
		} else {
			System.out.println("\n✗ Login failed: " + loginResponse.getErrorMessage());
		}
	}

	private String readPasswordSecurely() {
		if (System.console() != null) {
			char[] pwdChars = System.console().readPassword();
			return new String(pwdChars);
		} else {
			return consoleInput.nextLine().trim();
		}
	}

	/**
	 * Parse the server wrapper, store the token, run forced-password-change if needed,
	 * then route to the correct role menu.
	 *
	 * The server returns { "success": true, "data": { token, userId, username, fullName,
	 * role, forcePasswordChange } }. Jackson maps this to a nested Map, so the login
	 * fields live under the "data" key.
	 */
	@SuppressWarnings("unchecked")
	private void handleSuccessfulLogin(Map<String, Object> responseWrapper) {
		Map<String, Object> loginData = (Map<String, Object>) responseWrapper.get("data");

		String token = (String) loginData.get("token");
		Integer userId = (Integer) loginData.get("userId");
		String username = (String) loginData.get("username");
		String fullName = (String) loginData.get("fullName");
		String role = (String) loginData.get("role");
		boolean forcePasswordChange = Boolean.TRUE.equals(loginData.get("forcePasswordChange"));

		apiClient.setAuthenticationToken(token);
		System.out.println("\n✓ Login successful. Role: " + role);

		if (forcePasswordChange) {
			new ChangePasswordScreen(consoleInput, apiClient).display();
		}

		SessionContext session = new SessionContext(userId, username, fullName, role);
		routeToRoleMenu(session);
	}

	private void routeToRoleMenu(SessionContext session) {
		switch (session.getRole()) {
			case "ADMIN" -> new AdminMenuScreen(consoleInput, apiClient, session).display();
			case "MANAGER" -> new ManagerMenuScreen(consoleInput, apiClient, session).display();
			case "EMPLOYEE" -> new EmployeeMenuScreen(consoleInput, apiClient, session).display();
			default -> System.out.println("\n⚠ Unknown role: " + session.getRole() + ". Cannot open menu.");
		}
	}
}
