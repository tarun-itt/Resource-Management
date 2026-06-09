package com.prm.client.screen.employee;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 5.2 — My Timesheets.
 * Lists all submitted timesheets for the logged-in employee and supports
 * a detailed drill-down showing per-project hours and activity tags.
 */
public class MyTimesheetsScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public MyTimesheetsScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> viewAllTimesheets();
				case "2" -> viewTimesheetDetail();
				case "3" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	private void printMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MY TIMESHEETS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. View All Timesheets");
		System.out.println("2. View Timesheet Detail");
		System.out.println("3. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}

	// ── View All Timesheets ────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewAllTimesheets() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/employee/timesheets",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		List<Map<String, Object>> timesheets = (List<Map<String, Object>>) response.getBody().get("data");

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MY TIMESHEETS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		if (timesheets == null || timesheets.isEmpty()) {
			System.out.println("  No timesheets found.");
		} else {
			System.out.printf("  %-6s %-14s %-8s %-12s%n", "ID", "Week Start", "Hours", "Status");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> ts : timesheets) {
				System.out.printf("  %-6s %-14s %-8s %-12s%n",
						ts.get("timesheetId"),
						ts.get("weekStart"),
						ts.get("totalHours"),
						ts.get("status"));
			}
			ConsoleFormatter.printSeparator();
			System.out.println("  Total submitted: " + timesheets.size());
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	// ── View Timesheet Detail ──────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewTimesheetDetail() {
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter Timesheet ID: ");
		String idInput = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/employee/timesheets/" + idInput,
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		Map<String, Object> ts = (Map<String, Object>) response.getBody().get("data");

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("TIMESHEET DETAIL");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.println("  Week Start   : " + ts.get("weekStart"));
		System.out.println("  Total Hours  : " + ts.get("totalHours"));
		System.out.println("  Status       : " + ts.get("status"));
		System.out.println("  Submitted At : " + ts.getOrDefault("submittedAt", "-"));
		ConsoleFormatter.printSeparator();

		List<Map<String, Object>> entries = (List<Map<String, Object>>) ts.getOrDefault("entries", List.of());
		if (!entries.isEmpty()) {
			System.out.println("  PROJECT BREAKDOWN");
			System.out.printf("  %-6s %-24s %-8s %s%n", "ID", "Project", "Hours", "Activity Tags");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> e : entries) {
				List<?> tags = (List<?>) e.getOrDefault("activityTags", List.of());
				String tagStr = tags.isEmpty() ? "-" : String.join(", ", tags.stream()
						.map(Object::toString).toList());
				System.out.printf("  %-6s %-24s %-8s %s%n",
						e.get("entryId"),
						e.get("projectName"),
						e.get("hoursLogged"),
						tagStr);
			}
			ConsoleFormatter.printSeparator();
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}
}
