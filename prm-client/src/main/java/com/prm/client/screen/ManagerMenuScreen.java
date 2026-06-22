package com.prm.client.screen;

import com.prm.client.SessionContext;
import com.prm.client.api.ApiClient;
import com.prm.client.screen.manager.AllocateResourceScreen;
import com.prm.client.screen.manager.AiAssistantScreen;
import com.prm.client.screen.manager.BlockedResourcesScreen;
import com.prm.client.screen.manager.MyProjectsScreen;
import com.prm.client.screen.manager.ResourceDashboardScreen;
import com.prm.client.screen.manager.TeamTimesheetsScreen;
import com.prm.client.util.ConsoleFormatter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

/**
 * Screen 4 — Manager Menu.
 * Entry point for all manager operations. Sub-screens are implemented in Day 8.
 */
public class ManagerMenuScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;
	private final SessionContext session;

	public ManagerMenuScreen(Scanner consoleInput, ApiClient apiClient, SessionContext session) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
		this.session = session;
	}

	/**
	 * Display the manager menu and dispatch to sub-screens in a loop.
	 * Returns when the user logs out.
	 */
	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> new ResourceDashboardScreen(consoleInput, apiClient).display();
				case "2" -> new AllocateResourceScreen(consoleInput, apiClient).display();
				case "3" -> new MyProjectsScreen(consoleInput, apiClient).display();
				case "4" -> new TeamTimesheetsScreen(consoleInput, apiClient).display();
				case "5" -> new AiAssistantScreen(consoleInput, apiClient).display();
				case "6" -> new BlockedResourcesScreen(consoleInput, apiClient).display();
				case "7" -> {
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
		ConsoleFormatter.printBoxLine("MANAGER MENU");
		ConsoleFormatter.printBoxLine("Welcome, " + session.getFullName() + "  |  " + dateTime);
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. Resource Dashboard");
		System.out.println("2. Allocate Resource");
		System.out.println("3. My Projects");
		System.out.println("4. Team Timesheets");
		System.out.println("5. AI Assistant");
		System.out.println("6. Blocked Resources");
		System.out.println("7. Logout");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}
}
