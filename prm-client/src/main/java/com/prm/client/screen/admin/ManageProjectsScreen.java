package com.prm.client.screen.admin;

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
 * Screen 3.2 — Manage Projects.
 * Hosts sub-screens: Create Project, View All, Update Details, Manage Milestones.
 */
public class ManageProjectsScreen {

	private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
	private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public ManageProjectsScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> createProject();
				case "2" -> viewAllProjects();
				case "3" -> updateProject();
				case "4" -> manageMilestones();
				case "5" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	// ── Create Project ─────────────────────────────────────────────

	private void createProject() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("CREATE PROJECT");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		Map<String, Object> body = new HashMap<>();
		body.put("name", readRequiredString("Project Name        : "));
		body.put("description", readOptionalString("Description         : "));
		body.put("startDate", readDate("Start Date (DD-MM-YYYY): "));
		body.put("endDate", readDate("End Date   (DD-MM-YYYY): "));
		body.put("status", resolveProjectStatus(readRequiredString("Status (1)PLANNED (2)ACTIVE (3)ON_HOLD: ")));
		body.put("managerId", readOptionalInteger("Assign Manager ID   : "));
		body.put("totalStoryPoints", readOptionalInteger("Total Story Points  : "));

		ConsoleFormatter.printSeparator();
		System.out.print("[S] Save  [B] Back: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"S".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/admin/projects",
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nProject created. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	// ── View All Projects ──────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewAllProjects() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/admin/projects",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		List<Map<String, Object>> projects = (List<Map<String, Object>>) response.getBody().get("data");
		printProjectTable(projects);

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	private void printProjectTable(List<Map<String, Object>> projects) {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("ALL PROJECTS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.printf("%-6s %-22s %-12s %-10s %-12s%n",
				"ID", "Name", "Manager ID", "Status", "SP Done/Total");
		ConsoleFormatter.printSeparator();

		for (Map<String, Object> p : projects) {
			String endDate = formatServerDate(String.valueOf(p.getOrDefault("endDate", "")));
			System.out.printf("%-6s %-22s %-12s %-10s %s / %s%n",
					p.get("projectId"),
					p.get("name"),
					p.getOrDefault("managerId", "-"),
					p.getOrDefault("status", "-"),
					p.getOrDefault("spDone", 0),
					p.getOrDefault("totalStoryPoints", 0));
		}

		ConsoleFormatter.printSeparator();
		System.out.println("Total: " + projects.size());
	}

	// ── Update Project ─────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void updateProject() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("UPDATE PROJECT DETAILS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.print("Enter Project ID: ");
		String projectId = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> getResponse = apiClient.get(
				"/api/admin/projects/" + projectId,
				new TypeReference<>() {});

		if (!getResponse.isSuccessful()) {
			System.out.println("\n✗ " + getResponse.getErrorMessage());
			return;
		}

		Map<String, Object> project = (Map<String, Object>) getResponse.getBody().get("data");
		System.out.println("\n── " + project.get("name") + " ───────────────────────────────────");
		System.out.println("Press Enter to keep current value.");

		Map<String, Object> updateBody = new HashMap<>();
		updateBody.put("name", promptField("Project Name   ", String.valueOf(project.get("name"))));
		updateBody.put("description", promptField("Description    ", String.valueOf(project.getOrDefault("description", ""))));

		String currentStart = formatServerDate(String.valueOf(project.getOrDefault("startDate", "")));
		String currentEnd = formatServerDate(String.valueOf(project.getOrDefault("endDate", "")));
		String newStart = promptField("Start Date     ", currentStart);
		String newEnd = promptField("End Date       ", currentEnd);
		updateBody.put("startDate", parseDisplayDate(newStart));
		updateBody.put("endDate", parseDisplayDate(newEnd));

		System.out.println("Status: (1) PLANNED  (2) ACTIVE  (3) ON_HOLD  (4) COMPLETED");
		String statusChoice = promptField("Status choice  ", "");
		if (!statusChoice.isEmpty()) {
			updateBody.put("status", resolveFullProjectStatus(statusChoice));
		}

		String managerInput = promptField("Manager ID     ", String.valueOf(project.getOrDefault("managerId", "")));
		if (!managerInput.isEmpty()) {
			try {
				updateBody.put("managerId", Integer.parseInt(managerInput));
			} catch (NumberFormatException ignored) {
			}
		}

		String spInput = promptField("Story Points   ", String.valueOf(project.getOrDefault("totalStoryPoints", 0)));
		try {
			updateBody.put("totalStoryPoints", Integer.parseInt(spInput));
		} catch (NumberFormatException ignored) {
		}

		ConsoleFormatter.printSeparator();
		System.out.print("[S] Save  [B] Cancel: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"S".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> updateResponse = apiClient.put(
				"/api/admin/projects/" + projectId,
				updateBody,
				new TypeReference<>() {});

		if (updateResponse.isSuccessful()) {
			System.out.println("\n✓ Project updated.");
		} else {
			System.out.println("\n✗ " + updateResponse.getErrorMessage());
		}
	}

	// ── Manage Milestones ──────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void manageMilestones() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MILESTONES");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.print("Enter Project ID: ");
		String projectId = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> projectResponse = apiClient.get(
				"/api/admin/projects/" + projectId,
				new TypeReference<>() {});

		if (!projectResponse.isSuccessful()) {
			System.out.println("\n✗ " + projectResponse.getErrorMessage());
			return;
		}

		Map<String, Object> project = (Map<String, Object>) projectResponse.getBody().get("data");
		System.out.println("\n── " + project.get("name") + " ───────────────────────────────────");

		boolean running = true;

		while (running) {
			List<Map<String, Object>> milestones = fetchMilestones(projectId);
			printMilestoneTable(milestones, project);
			System.out.println("1. Add Milestone\n2. Update Milestone Status\n3. Delete Milestone\n4. Back");
			System.out.print("\nEnter option: ");
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> addMilestone(projectId);
				case "2" -> updateMilestoneStatus(projectId, milestones);
				case "3" -> deleteMilestone(projectId, milestones);
				case "4" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> fetchMilestones(String projectId) {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/admin/projects/" + projectId + "/milestones",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			return List.of();
		}

		return (List<Map<String, Object>>) response.getBody().get("data");
	}

	private void printMilestoneTable(List<Map<String, Object>> milestones, Map<String, Object> project) {
		System.out.println();
		System.out.printf("%-4s %-22s %-12s %-10s %-12s%n", "#", "Title", "Due Date", "SP", "Status");
		ConsoleFormatter.printSeparator();

		int totalSp = 0;
		int doneSp = 0;

		for (int i = 0; i < milestones.size(); i++) {
			Map<String, Object> m = milestones.get(i);
			int sp = toInt(m.get("storyPoints"));
			String status = String.valueOf(m.get("status"));
			totalSp += sp;
			if ("DONE".equals(status)) {
				doneSp += sp;
			}
			System.out.printf("%-4d %-22s %-12s %-10d %-12s%n",
					i + 1,
					m.get("title"),
					formatServerDate(String.valueOf(m.getOrDefault("dueDate", ""))),
					sp,
					status);
		}

		ConsoleFormatter.printSeparator();
		System.out.printf("Total: %d SP   |   Completed: %d SP   |   Remaining: %d SP%n",
				totalSp, doneSp, totalSp - doneSp);
	}

	private void addMilestone(String projectId) {
		System.out.print("\nMilestone Title  : ");
		String title = consoleInput.nextLine().trim();

		String isoDate = readDate("Due Date (DD-MM-YYYY): ");
		System.out.print("Story Points     : ");
		int sp = 0;
		try {
			sp = Integer.parseInt(consoleInput.nextLine().trim());
		} catch (NumberFormatException ignored) {
		}

		Map<String, Object> body = Map.of("title", title, "dueDate", isoDate, "storyPoints", sp);
		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/admin/projects/" + projectId + "/milestones",
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nMilestone added. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	private void deleteMilestone(String projectId, List<Map<String, Object>> milestones) {
		if (milestones.isEmpty()) {
			System.out.println("\n⚠ No milestones to delete.");
			return;
		}

		System.out.print("\nEnter Milestone # to delete: ");
		int index = parseIndex(consoleInput.nextLine().trim(), milestones.size());

		if (index < 0) {
			System.out.println("\n⚠ Invalid selection.");
			return;
		}

		Map<String, Object> milestone = milestones.get(index);
		Object milestoneId = milestone.get("milestoneId");
		System.out.printf("\n  Delete milestone '%s'? [Y/N]: ", milestone.get("title"));
		String confirm = consoleInput.nextLine().trim().toUpperCase();
		if (!"Y".equals(confirm)) {
			System.out.println("  Cancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> response = apiClient.delete(
				"/api/admin/projects/" + projectId + "/milestones/" + milestoneId,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nMilestone deleted. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	private void updateMilestoneStatus(String projectId, List<Map<String, Object>> milestones) {
		if (milestones.isEmpty()) {
			System.out.println("\n⚠ No milestones to update.");
			return;
		}

		System.out.print("\nEnter Milestone #: ");
		int index = parseIndex(consoleInput.nextLine().trim(), milestones.size());

		if (index < 0) {
			System.out.println("\n⚠ Invalid selection.");
			return;
		}

		System.out.println("New Status: (1) NOT_STARTED  (2) IN_PROGRESS  (3) DONE");
		System.out.print("Enter choice: ");
		String status = resolveMilestoneStatus(consoleInput.nextLine().trim());

		Object milestoneId = milestones.get(index).get("milestoneId");
		Map<String, Object> body = Map.of("status", status);
		ApiResponse<Map<String, Object>> response = apiClient.put(
				"/api/admin/projects/" + projectId + "/milestones/" + milestoneId,
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nMilestone updated. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	// ── Helpers ────────────────────────────────────────────────────

	private String readRequiredString(String prompt) {
		System.out.print(prompt);
		return consoleInput.nextLine().trim();
	}

	private String readOptionalString(String prompt) {
		System.out.print(prompt);
		return consoleInput.nextLine().trim();
	}

	private Integer readOptionalInteger(String prompt) {
		System.out.print(prompt);
		String input = consoleInput.nextLine().trim();
		try {
			return input.isEmpty() ? null : Integer.parseInt(input);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private String readDate(String prompt) {
		while (true) {
			System.out.print(prompt);
			String input = consoleInput.nextLine().trim();
			try {
				LocalDate date = LocalDate.parse(input, DISPLAY_FORMAT);
				return date.format(ISO_FORMAT);
			} catch (DateTimeParseException e) {
				System.out.println("⚠ Invalid date. Use DD-MM-YYYY format.");
			}
		}
	}

	private String parseDisplayDate(String displayDate) {
		try {
			return LocalDate.parse(displayDate, DISPLAY_FORMAT).format(ISO_FORMAT);
		} catch (DateTimeParseException e) {
			return displayDate;
		}
	}

	private String formatServerDate(String isoDate) {
		try {
			return LocalDate.parse(isoDate, ISO_FORMAT).format(DISPLAY_FORMAT);
		} catch (DateTimeParseException e) {
			return isoDate;
		}
	}

	private String promptField(String label, String current) {
		System.out.printf("%-15s [%s]: ", label, current);
		String input = consoleInput.nextLine().trim();
		return input.isEmpty() ? current : input;
	}

	private String resolveProjectStatus(String choice) {
		return switch (choice) {
			case "2" -> "ACTIVE";
			case "3" -> "ON_HOLD";
			default -> "PLANNED";
		};
	}

	private String resolveFullProjectStatus(String choice) {
		return switch (choice) {
			case "2" -> "ACTIVE";
			case "3" -> "ON_HOLD";
			case "4" -> "COMPLETED";
			default -> "PLANNED";
		};
	}

	private String resolveMilestoneStatus(String choice) {
		return switch (choice) {
			case "2" -> "IN_PROGRESS";
			case "3" -> "DONE";
			default -> "NOT_STARTED";
		};
	}

	private int parseIndex(String input, int size) {
		try {
			int number = Integer.parseInt(input);
			if (number < 1 || number > size) {
				return -1;
			}
			return number - 1;
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private int toInt(Object value) {
		if (value instanceof Integer i) {
			return i;
		}
		try {
			return Integer.parseInt(String.valueOf(value));
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private void printMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MANAGE PROJECTS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. Create Project");
		System.out.println("2. View All Projects");
		System.out.println("3. Update Project Details");
		System.out.println("4. Manage Milestones");
		System.out.println("5. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}
}
