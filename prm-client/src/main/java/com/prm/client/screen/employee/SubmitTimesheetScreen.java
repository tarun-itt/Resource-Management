package com.prm.client.screen.employee;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 5.1 — Submit Timesheet.
 * Interactive flow: shows active allocations, then collects hours and activity
 * tags per project for the chosen week. Confirms before submitting.
 */
public class SubmitTimesheetScreen {

	private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
	private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public SubmitTimesheetScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("SUBMIT TIMESHEET");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		// Check pending reminder and freeze status first
		if (checkFreezeAndReminder()) {
			// Access is frozen — block all further action
			System.out.print("\n[B] Back: ");
			consoleInput.nextLine();
			return;
		}

		// Step 1 — Fetch active allocations
		List<Map<String, Object>> allocations = fetchMyAllocations();
		if (allocations == null) return;

		if (allocations.isEmpty()) {
			System.out.println("  You have no active allocations. Nothing to submit.");
			System.out.print("\n[B] Back: ");
			consoleInput.nextLine();
			return;
		}

		// Step 2 — Choose week
		String weekStart = chooseWeek();
		if (weekStart == null) return;

		// Step 3 — Collect entries per allocated project
		System.out.println("\n  Enter hours and activity tags for each project:");
		System.out.println("  (Activity tags: comma-separated, e.g.  DEVELOPMENT,REVIEW)");
		ConsoleFormatter.printSeparator();

		List<Map<String, Object>> entries = new ArrayList<>();
		for (Map<String, Object> alloc : allocations) {
			Object projectId   = alloc.get("projectId");
			Object projectName = alloc.get("projectName");

			System.out.printf("%n  Project: %-24s (ID: %s)%n", projectName, projectId);

			System.out.print("  Hours logged (0 = skip): ");
			String hoursInput = consoleInput.nextLine().trim();
			int hours;
			try {
				hours = Integer.parseInt(hoursInput);
			} catch (NumberFormatException e) {
				System.out.println("  ⚠ Invalid number — skipping this project.");
				continue;
			}
			if (hours < 0) {
				System.out.println("  ⚠ Hours cannot be negative — skipping.");
				continue;
			}
			if (hours == 0) continue;

			System.out.print("  Activity tags       : ");
			String tagsInput = consoleInput.nextLine().trim();
			List<String> tags = new ArrayList<>();
			if (!tagsInput.isEmpty()) {
				for (String t : tagsInput.split(",")) {
					String tag = t.trim().toUpperCase();
					if (!tag.isEmpty()) tags.add(tag);
				}
			}

			Map<String, Object> entry = new HashMap<>();
			entry.put("projectId", projectId);
			entry.put("hoursLogged", hours);
			entry.put("activityTags", tags);
			entries.add(entry);
		}

		if (entries.isEmpty()) {
			System.out.println("\n  No hours entered. Nothing to submit.");
			System.out.print("\n[B] Back: ");
			consoleInput.nextLine();
			return;
		}

		// Step 4 — Review summary before confirming
		ConsoleFormatter.printSeparator();
		System.out.println("\n  SUMMARY — Week of " + weekStart);
		System.out.printf("  %-24s %-8s %s%n", "Project", "Hours", "Tags");
		ConsoleFormatter.printSeparator();
		int totalHours = 0;
		for (Map<String, Object> entry : entries) {
			// find project name from allocations
			String pName = lookupProjectName(allocations, entry.get("projectId"));
			@SuppressWarnings("unchecked")
			List<String> tags = (List<String>) entry.get("activityTags");
			int h = (int) entry.get("hoursLogged");
			totalHours += h;
			System.out.printf("  %-24s %-8d %s%n", pName, h, String.join(", ", tags));
		}
		ConsoleFormatter.printSeparator();
		System.out.println("  Total hours: " + totalHours);

		System.out.print("\n[S] Submit  [B] Cancel: ");
		String confirm = consoleInput.nextLine().trim().toUpperCase();
		if (!"S".equals(confirm)) {
			System.out.println("\nCancelled.");
			return;
		}

		// Step 5 — POST to server
		Map<String, Object> body = new HashMap<>();
		body.put("weekStart", weekStart);
		body.put("entries", entries);

		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/employee/timesheets",
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			Map<String, Object> ts = (Map<String, Object>) response.getBody().get("data");
			System.out.println("\n✓ Timesheet submitted! ID: " + ts.get("timesheetId")
					+ "  |  Status: " + ts.get("status"));
		} else {
			String errMsg = response.getErrorMessage();
			if (errMsg != null && errMsg.contains("TIMESHEET_ACCESS_FROZEN")) {
				System.out.println("\n✗ Your timesheet access is restricted due to a missed submission.");
				System.out.println("  Please contact your reporting manager to restore access.");
			} else {
				System.out.println("\n✗ " + errMsg);
			}
		}
		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	// ── Helpers ────────────────────────────────────────────────────

	/**
	 * Fetches the pending-reminder/freeze status from the server.
	 * Prints appropriate messages and returns {@code true} if the account is
	 * frozen (caller should block submission), {@code false} otherwise.
	 */
	@SuppressWarnings("unchecked")
	private boolean checkFreezeAndReminder() {
		ApiResponse<Map<String, Object>> resp = apiClient.get(
				"/api/employee/timesheets/reminder",
				new TypeReference<>() {});
		if (!resp.isSuccessful()) {
			// Non-critical — just show nothing and continue
			return false;
		}
		Map<String, Object> data = (Map<String, Object>) resp.getBody().get("data");
		boolean frozen = Boolean.TRUE.equals(data.get("timesheetFrozen"));
		if (frozen) {
			ConsoleFormatter.printSeparator();
			System.out.println("  ╔══════════════════════════════════════════════════════╗");
			System.out.println("  ║  ⛔  TIMESHEET ACCESS RESTRICTED                    ║");
			System.out.println("  ║                                                      ║");
			System.out.println("  ║  You missed submitting your timesheet on time and    ║");
			System.out.println("  ║  your create/submit access has been frozen.          ║");
			System.out.println("  ║                                                      ║");
			System.out.println("  ║  Please contact your reporting manager to unblock.   ║");
			System.out.println("  ║  You can still VIEW your past timesheets.            ║");
			System.out.println("  ╚══════════════════════════════════════════════════════╝");
			ConsoleFormatter.printSeparator();
			return true;
		}
		// Show pending reminder if applicable
		if (Boolean.TRUE.equals(data.get("hasPending"))) {
			System.out.println("  ⚠ REMINDER: You have a pending timesheet for week "
					+ data.get("pendingWeekStart"));
			ConsoleFormatter.printSeparator();
		}
		return false;
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> fetchMyAllocations() {
		ApiResponse<Map<String, Object>> resp = apiClient.get(
				"/api/employee/allocations",
				new TypeReference<>() {});
		if (!resp.isSuccessful()) {
			System.out.println("  ✗ Could not load allocations: " + resp.getErrorMessage());
			return null;
		}
		return (List<Map<String, Object>>) resp.getBody().get("data");
	}

	private String chooseWeek() {
		System.out.println("  Use current week? (Enter = yes, or type a Monday date DD-MM-YYYY)");
		System.out.print("  Week start: ");
		String input = consoleInput.nextLine().trim();

		if (input.isEmpty()) {
			LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
			System.out.println("  Using: " + monday.format(DISPLAY_FORMAT));
			return monday.format(ISO_FORMAT);
		}

		try {
			LocalDate date = LocalDate.parse(input, DISPLAY_FORMAT);
			if (date.getDayOfWeek() != DayOfWeek.MONDAY) {
				date = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
				System.out.println("  (Adjusted to Monday: " + date.format(DISPLAY_FORMAT) + ")");
			}
			return date.format(ISO_FORMAT);
		} catch (DateTimeParseException e) {
			System.out.println("  ✗ Invalid date format. Use DD-MM-YYYY.");
			return null;
		}
	}

	private String lookupProjectName(List<Map<String, Object>> allocations, Object projectId) {
		for (Map<String, Object> a : allocations) {
			if (String.valueOf(a.get("projectId")).equals(String.valueOf(projectId))) {
				return String.valueOf(a.get("projectName"));
			}
		}
		return "Project " + projectId;
	}
}
