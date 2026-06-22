package com.prm.client.screen.manager;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 4.4 — Team Timesheets.
 * Read-only view of the manager's team timesheets for a given week.
 * Defaults to the current week; allows browsing by arbitrary week-start date.
 */
public class TeamTimesheetsScreen {

	private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
	private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public TeamTimesheetsScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> viewTimesheets(null);
				case "2" -> browseByWeek();
				case "3" -> viewEmployeeDetail();
				case "4" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	private void printMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("TEAM TIMESHEETS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. View This Week");
		System.out.println("2. View by Week");
		System.out.println("3. Employee Detail");
		System.out.println("4. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}

	// ── Employee Detail ───────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewEmployeeDetail() {
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter Employee ID: ");
		String empIdInput = consoleInput.nextLine().trim();
		if (empIdInput.isEmpty()) return;

		System.out.print("Week start (DD-MM-YYYY, or Enter = current week): ");
		String dateInput = consoleInput.nextLine().trim();

		String endpoint = "/api/manager/timesheets/employees/" + empIdInput;
		if (!dateInput.isEmpty()) {
			try {
				LocalDate date = LocalDate.parse(dateInput, DISPLAY_FORMAT);
				if (date.getDayOfWeek() != DayOfWeek.MONDAY) {
					date = date.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
					System.out.println("  (Adjusted to Monday: " + date.format(DISPLAY_FORMAT) + ")");
				}
				endpoint += "?weekStart=" + date.format(ISO_FORMAT);
			} catch (DateTimeParseException e) {
				System.out.println("\n✗ Invalid date format. Use DD-MM-YYYY.");
				return;
			}
		}

		ApiResponse<Map<String, Object>> response = apiClient.get(endpoint, new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			System.out.print("\n[B] Back: ");
			consoleInput.nextLine();
			return;
		}

		Map<String, Object> ts = (Map<String, Object>) response.getBody().get("data");
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("TIMESHEET DETAIL  |  " + ts.getOrDefault("employeeName", empIdInput)
				+ "  |  Week: " + ts.getOrDefault("weekStart", ""));
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		String status = String.valueOf(ts.getOrDefault("status", ""));
		if ("MISSED".equals(status)) {
			System.out.println("  ⚠ Status: MISSED — no timesheet submitted for this week.");
		} else {
			System.out.printf("  Status: %-12s  Submitted: %s%n",
					status, ts.getOrDefault("submittedAt", ""));
			System.out.printf("  Total Hours: %s%n", ts.getOrDefault("totalHoursLogged", 0));
			ConsoleFormatter.printSeparator();

			List<Map<String, Object>> entries =
					(List<Map<String, Object>>) ts.getOrDefault("entries", List.of());
			if (!entries.isEmpty()) {
				System.out.printf("  %-26s %-8s %s%n", "Project", "Hours", "Tags");
				ConsoleFormatter.printSeparator();
				for (Map<String, Object> e : entries) {
					List<?> tags = (List<?>) e.getOrDefault("activityTags", List.of());
					String tagStr = tags.isEmpty() ? "" : String.join(", ",
							tags.stream().map(Object::toString).toList());
					System.out.printf("  %-26s %-8s %s%n",
							e.get("projectName"), e.get("hoursLogged"), tagStr);
				}
				ConsoleFormatter.printSeparator();
			}
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	// ── Browse by week ─────────────────────────────────────────────

	private void browseByWeek() {
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter week-start date (DD-MM-YYYY, Monday): ");
		String input = consoleInput.nextLine().trim();

		if (input.isEmpty()) {
			System.out.println("\n✗ Date is required.");
			return;
		}

		LocalDate date;
		try {
			date = LocalDate.parse(input, DISPLAY_FORMAT);
		} catch (DateTimeParseException e) {
			System.out.println("\n✗ Invalid date format. Use DD-MM-YYYY.");
			return;
		}

		if (date.getDayOfWeek() != DayOfWeek.MONDAY) {
			// Snap to the Monday of the entered week for usability
			date = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
			System.out.println("  (Adjusted to Monday: " + date.format(DISPLAY_FORMAT) + ")");
		}

		viewTimesheets(date.format(ISO_FORMAT));
	}

	// ── View Timesheets ────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewTimesheets(String weekStartIso) {
		String endpoint = "/api/manager/timesheets";
		if (weekStartIso != null) {
			endpoint += "?weekStart=" + weekStartIso;
		}

		ApiResponse<Map<String, Object>> response = apiClient.get(
				endpoint,
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		List<Map<String, Object>> entries = (List<Map<String, Object>>) response.getBody().get("data");

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		String weekLabel = weekStartIso != null ? weekStartIso : "Current Week";
		ConsoleFormatter.printBoxLine("TEAM TIMESHEETS  |  " + weekLabel);
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		if (entries == null || entries.isEmpty()) {
			System.out.println("  No timesheet entries found for this week.");
		} else {
			System.out.printf("  %-22s %-22s %-8s %-10s%n",
					"Employee", "Project", "Hours", "Status");
			ConsoleFormatter.printSeparator();

			int missed = 0;
			String lastEmployee = null;

			for (Map<String, Object> entry : entries) {
				String empName = String.valueOf(entry.get("employeeName"));
				String displayEmp = empName.equals(lastEmployee) ? "" : empName;
				lastEmployee = empName;

				String status = String.valueOf(entry.get("status"));
				if ("MISSED".equals(status)) missed++;

				List<?> tags = (List<?>) entry.getOrDefault("activityTags", List.of());
				String tagStr = tags.isEmpty() ? "" : " [" + String.join(", ", tags.stream()
						.map(Object::toString).toList()) + "]";

				System.out.printf("  %-22s %-22s %-8s %-10s%s%n",
						displayEmp,
						entry.get("projectName"),
						entry.get("hoursLogged"),
						status,
						tagStr);
			}

			ConsoleFormatter.printSeparator();
			System.out.printf("  Total entries: %d   |   Missed: %d%n", entries.size(), missed);
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}
}
