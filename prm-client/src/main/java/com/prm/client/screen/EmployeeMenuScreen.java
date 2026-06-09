package com.prm.client.screen;

import com.prm.client.SessionContext;
import com.prm.client.api.ApiClient;
import com.prm.client.screen.employee.MyAllocationsScreen;
import com.prm.client.screen.employee.MyTimesheetsScreen;
import com.prm.client.screen.employee.SubmitTimesheetScreen;
import com.prm.client.util.ConsoleFormatter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

/**
 * Screen 5 — Employee Menu.
 * Entry point for all employee operations. Sub-screens are implemented in Day 9.
 */
public class EmployeeMenuScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;
	private final SessionContext session;

	public EmployeeMenuScreen(Scanner consoleInput, ApiClient apiClient, SessionContext session) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
		this.session = session;
	}

	/**
	 * Display the employee menu and dispatch to sub-screens in a loop.
	 * Returns when the user logs out.
	 */
	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> new SubmitTimesheetScreen(consoleInput, apiClient).display();
				case "2" -> new MyTimesheetsScreen(consoleInput, apiClient).display();
				case "3" -> new MyAllocationsScreen(consoleInput, apiClient).display();
				case "4" -> {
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
		ConsoleFormatter.printBoxLine("EMPLOYEE MENU");
		ConsoleFormatter.printBoxLine("Welcome, " + session.getFullName() + "  |  " + dateTime);
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. Submit Timesheet");
		System.out.println("2. My Timesheets");
		System.out.println("3. My Allocations");
		System.out.println("4. Logout");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}
}
