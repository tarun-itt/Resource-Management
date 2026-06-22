package com.prm.client.screen.manager;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Manager screen — Frozen / Blocked Resources.
 *
 * Shows all team members whose timesheet access has been frozen after two
 * missed reminders. Allows the manager to unblock (restore access for) any
 * listed resource.
 *
 * API used:
 *   GET  /api/manager/timesheets/blocked          → list frozen team members
 *   POST /api/manager/timesheets/unblock/{id}     → restore one member's access
 */
public class BlockedResourcesScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public BlockedResourcesScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;
		while (running) {
			ConsoleFormatter.printBlankLine();
			ConsoleFormatter.printBoxTop();
			ConsoleFormatter.printBoxLine("BLOCKED RESOURCES — TIMESHEET ACCESS FROZEN");
			ConsoleFormatter.printBoxBottom();
			ConsoleFormatter.printBlankLine();

			List<Map<String, Object>> blocked = fetchBlockedResources();
			if (blocked == null) {
				// API error — go back
				System.out.print("\n[B] Back: ");
				consoleInput.nextLine();
				return;
			}

			if (blocked.isEmpty()) {
				System.out.println("  ✓ No team members currently have frozen timesheet access.");
				System.out.print("\n[B] Back: ");
				consoleInput.nextLine();
				return;
			}

			printBlockedTable(blocked);

			System.out.println();
			System.out.println("[U] Unblock a resource   [R] Refresh   [B] Back");
			System.out.print("Enter option: ");
			String choice = consoleInput.nextLine().trim().toUpperCase();

			switch (choice) {
				case "U" -> unblockResource(blocked);
				case "R" -> { /* loop re-fetches */ }
				case "B" -> running = false;
				default  -> System.out.println("⚠ Invalid option.");
			}
		}
	}

	// ── Helpers ─────────────────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> fetchBlockedResources() {
		ApiResponse<Map<String, Object>> resp = apiClient.get(
				"/api/manager/timesheets/blocked",
				new TypeReference<>() {});
		if (!resp.isSuccessful()) {
			System.out.println("  ✗ Could not load blocked resources: " + resp.getErrorMessage());
			return null;
		}
		return (List<Map<String, Object>>) resp.getBody().get("data");
	}

	private void printBlockedTable(List<Map<String, Object>> blocked) {
		System.out.printf("  %-4s %-6s %-22s %-28s %-16s %s%n",
				"#", "ID", "Name", "Email", "Designation", "Frozen Since");
		ConsoleFormatter.printSeparator();
		int idx = 1;
		for (Map<String, Object> r : blocked) {
			System.out.printf("  %-4d %-6s %-22s %-28s %-16s %s%n",
					idx++,
					r.getOrDefault("employeeId", "—"),
					r.getOrDefault("employeeName", "—"),
					r.getOrDefault("email", "—"),
					r.getOrDefault("designation", "—"),
					formatFrozenAt(r.get("frozenAt")));
		}
		ConsoleFormatter.printSeparator();
	}

	private void unblockResource(List<Map<String, Object>> blocked) {
		System.out.print("\n  Enter row number to unblock (or 0 to cancel): ");
		String input = consoleInput.nextLine().trim();
		int row;
		try {
			row = Integer.parseInt(input);
		} catch (NumberFormatException e) {
			System.out.println("  ⚠ Invalid number.");
			return;
		}
		if (row == 0) return;
		if (row < 1 || row > blocked.size()) {
			System.out.println("  ⚠ Row number out of range.");
			return;
		}

		Map<String, Object> resource = blocked.get(row - 1);
		Object employeeId   = resource.get("employeeId");
		Object employeeName = resource.get("employeeName");

		System.out.printf("%n  Unblock %s (ID: %s)? [Y/N]: ", employeeName, employeeId);
		String confirm = consoleInput.nextLine().trim().toUpperCase();
		if (!"Y".equals(confirm)) {
			System.out.println("  Cancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> resp = apiClient.post(
				"/api/manager/timesheets/unblock/" + employeeId,
				Map.of(),
				new TypeReference<>() {});

		if (resp.isSuccessful()) {
			System.out.println("\n  ✓ Access restored for " + employeeName
					+ ". They have been notified by email.");
		} else {
			System.out.println("\n  ✗ " + resp.getErrorMessage());
		}
	}

	/**
	 * The server sends frozenAt as an ISO-8601 string array
	 * [year, month, day, hour, minute, second] or as a plain string.
	 * Display just the date portion for readability.
	 */
	private String formatFrozenAt(Object raw) {
		if (raw == null) return "—";
		String s = raw.toString();
		// ISO array representation from Jackson: "[2025,6,10,9,0,0]"
		if (s.startsWith("[")) {
			// parse year/month/day from the array string
			s = s.replaceAll("[\\[\\]\\s]", "");
			String[] parts = s.split(",");
			if (parts.length >= 3) {
				return String.format("%s-%s-%s", parts[0],
						parts[1].length() == 1 ? "0" + parts[1] : parts[1],
						parts[2].length() == 1 ? "0" + parts[2] : parts[2]);
			}
		}
		// ISO string "2025-06-10T09:00:00" — take first 10 chars
		if (s.length() >= 10) return s.substring(0, 10);
		return s;
	}
}
