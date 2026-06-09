package com.prm.client.screen;

import com.prm.client.SessionContext;
import com.prm.client.api.ApiClient;
import com.prm.client.screen.admin.ManageEmployeesScreen;
import com.prm.client.screen.admin.ManageProjectsScreen;
import com.prm.client.screen.admin.ManageUsersScreen;
import com.prm.client.screen.admin.SystemConfigScreen;
import com.prm.client.screen.admin.ViewAllocationsScreen;
import com.prm.client.util.ConsoleFormatter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

/**
 * Screen 3 — Admin Panel.
 * Entry point for all admin operations.
 */
public class AdminMenuScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;
	private final SessionContext session;

	public AdminMenuScreen(Scanner consoleInput, ApiClient apiClient, SessionContext session) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
		this.session = session;
	}

	/**
	 * Display the admin menu and dispatch to sub-screens in a loop.
	 * Returns when the user logs out.
	 */
	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> new ManageEmployeesScreen(consoleInput, apiClient).display();
				case "2" -> new ManageProjectsScreen(consoleInput, apiClient).display();
				case "3" -> new ViewAllocationsScreen(consoleInput, apiClient).display();
				case "4" -> new ManageUsersScreen(consoleInput, apiClient).display();
				case "5" -> new SystemConfigScreen(consoleInput, apiClient).display();
				case "6" -> {
					apiClient.clearAuthenticationToken();
					System.out.println("\nLogged out successfully.");
					running = false;
				}
				default -> System.out.println("\n⚠ Invalid option. Please try again.\n");
			}
		}
	}

	private void printMenu() {
		String dateTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy  HH:mm"));
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("ADMIN PANEL");
		ConsoleFormatter.printBoxLine("Welcome, " + session.getFullName() + "  |  " + dateTime);
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. Manage Employees");
		System.out.println("2. Manage Projects");
		System.out.println("3. View All Allocations");
		System.out.println("4. Manage Users");
		System.out.println("5. System Configuration");
		System.out.println("6. Logout");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}
}

