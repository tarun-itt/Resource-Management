package com.prm.client.screen.manager;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 4.2 — Allocate Resource.
 * Supports: allocate employee to project, end an active allocation,
 * and view current allocations for a project.
 */
public class AllocateResourceScreen {

	private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
	private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public AllocateResourceScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> new AiAssistantScreen(consoleInput, apiClient).skillMatch();
				case "2" -> allocateResource();
				case "3" -> endAllocation();
				case "4" -> viewProjectAllocations();
				case "5" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	private void printMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("ALLOCATE RESOURCE");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. Find resource using AI (recommended)");
		System.out.println("2. Allocate directly (I already know who I want)");
		System.out.println("3. End an existing allocation");
		System.out.println("4. View Project Allocations");
		System.out.println("5. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}

	// ── Allocate Resource ──────────────────────────────────────────

	private void allocateResource() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("NEW ALLOCATION");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		String employeeId = readRequiredString("Employee ID         : ");
		String projectId  = readRequiredString("Project ID          : ");
		String utilStr    = readRequiredString("Utilisation %       : ");
		String fromDate   = readDate("From Date (DD-MM-YYYY): ");
		String toDate     = readDate("To Date   (DD-MM-YYYY): ");

		if (fromDate == null || toDate == null) {
			return;
		}

		int utilisation;
		try {
			utilisation = Integer.parseInt(utilStr);
		} catch (NumberFormatException e) {
			System.out.println("\n✗ Utilisation must be a number.");
			return;
		}

		Map<String, Object> body = new HashMap<>();
		body.put("employeeId", Integer.parseInt(employeeId));
		body.put("projectId",  Integer.parseInt(projectId));
		body.put("utilisationPercentage", utilisation);
		body.put("fromDate", fromDate);
		body.put("toDate", toDate);

		ConsoleFormatter.printSeparator();
		System.out.print("[S] Save  [B] Cancel: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"S".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/manager/allocations",
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nAllocation created. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	// ── End Allocation ─────────────────────────────────────────────

	private void endAllocation() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("END ALLOCATION");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.print("Enter Allocation ID: ");
		String idInput = consoleInput.nextLine().trim();

		System.out.print("Confirm end this allocation? [Y] Yes  [B] Cancel: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"Y".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> response = apiClient.put(
				"/api/manager/allocations/" + idInput + "/end",
				Map.of(),
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nAllocation ended. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	// ── View Project Allocations ───────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewProjectAllocations() {
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter Project ID: ");
		String projectId = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/manager/allocations/project/" + projectId,
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		List<Map<String, Object>> allocations = (List<Map<String, Object>>) response.getBody().get("data");

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("PROJECT ALLOCATIONS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		if (allocations == null || allocations.isEmpty()) {
			System.out.println("  No active allocations found for this project.");
		} else {
			System.out.printf("  %-6s %-22s %-8s %-12s %-12s%n",
					"ID", "Employee", "Util%", "From", "To");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> a : allocations) {
				System.out.printf("  %-6s %-22s %-8s %-12s %-12s%n",
						a.get("allocationId"),
						a.get("employeeName"),
						a.get("utilisationPercentage") + "%",
						a.get("fromDate"),
						a.getOrDefault("toDate", "-"));
			}
			ConsoleFormatter.printSeparator();
			System.out.println("  Total allocations: " + allocations.size());
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	// ── Helpers ────────────────────────────────────────────────────

	private String readRequiredString(String prompt) {
		System.out.print(prompt);
		return consoleInput.nextLine().trim();
	}

	private String readDate(String prompt) {
		System.out.print(prompt);
		String input = consoleInput.nextLine().trim();
		if (input.isEmpty()) return null;
		try {
			LocalDate date = LocalDate.parse(input, DISPLAY_FORMAT);
			return date.format(ISO_FORMAT);
		} catch (DateTimeParseException e) {
			System.out.println("\n✗ Invalid date format. Use DD-MM-YYYY.");
			return null;
		}
	}
}
