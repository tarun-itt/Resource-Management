package com.prm.client.screen.admin;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 3.1 — Manage Employees.
 * Hosts sub-screens: View All, Update, Deactivate, Manage Skills, Assign Manager.
 */
public class ManageEmployeesScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public ManageEmployeesScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> viewAllEmployees();
				case "2" -> updateEmployee();
				case "3" -> deactivateEmployee();
				case "4" -> manageEmployeeSkills();
				case "5" -> assignManager();
				case "6" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	// ── View All Employees ─────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewAllEmployees() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/admin/employees",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		List<Map<String, Object>> employees = (List<Map<String, Object>>) response.getBody().get("data");
		printEmployeeTable(employees);

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	private void printEmployeeTable(List<Map<String, Object>> employees) {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("ALL EMPLOYEES");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.printf("%-6s %-20s %-15s %-10s%n", "ID", "Name", "Department", "Status");
		ConsoleFormatter.printSeparator();

		long allocated = 0;
		long bench = 0;

		for (Map<String, Object> emp : employees) {
			String status = String.valueOf(emp.get("status"));
			System.out.printf("%-6s %-20s %-15s %-10s%n",
					emp.get("employeeId"),
					emp.get("fullName"),
					emp.getOrDefault("department", "-"),
					status);
			if ("ALLOCATED".equals(status)) {
				allocated++;
			} else {
				bench++;
			}
		}

		ConsoleFormatter.printSeparator();
		System.out.printf("Total: %d   |   Allocated: %d   |   Bench: %d%n",
				employees.size(), allocated, bench);
	}

	// ── Update Employee ────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void updateEmployee() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("UPDATE EMPLOYEE");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.print("Enter Employee ID: ");
		String idInput = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> getResponse = apiClient.get(
				"/api/admin/employees/" + idInput,
				new TypeReference<>() {});

		if (!getResponse.isSuccessful()) {
			System.out.println("\n✗ " + getResponse.getErrorMessage());
			return;
		}

		Map<String, Object> emp = (Map<String, Object>) getResponse.getBody().get("data");
		System.out.println("\n── " + emp.get("fullName") + " ───────────────────────────────────");
		System.out.println("Press Enter to keep current value.");

		Map<String, Object> updateFields = new HashMap<>();
		updateFields.put("fullName", promptField("Full Name", String.valueOf(emp.get("fullName"))));
		updateFields.put("email", promptField("Email", String.valueOf(emp.get("email"))));
		updateFields.put("department", promptField("Department", String.valueOf(emp.getOrDefault("department", ""))));
		updateFields.put("designation", promptField("Designation", String.valueOf(emp.getOrDefault("designation", ""))));

		ConsoleFormatter.printSeparator();
		System.out.print("[S] Save  [B] Cancel: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"S".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> updateResponse = apiClient.put(
				"/api/admin/employees/" + idInput,
				updateFields,
				new TypeReference<>() {});

		if (updateResponse.isSuccessful()) {
			System.out.println("\n✓ Employee profile updated.");
		} else {
			System.out.println("\n✗ " + updateResponse.getErrorMessage());
		}
	}

	private String promptField(String label, String current) {
		System.out.printf("%-15s [%s]: ", label, current);
		String input = consoleInput.nextLine().trim();
		return input.isEmpty() ? current : input;
	}

	// ── Deactivate Employee ────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void deactivateEmployee() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("DEACTIVATE EMPLOYEE");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.print("Enter Employee ID: ");
		String idInput = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> getResponse = apiClient.get(
				"/api/admin/employees/" + idInput,
				new TypeReference<>() {});

		if (!getResponse.isSuccessful()) {
			System.out.println("\n✗ " + getResponse.getErrorMessage());
			return;
		}

		Map<String, Object> emp = (Map<String, Object>) getResponse.getBody().get("data");
		System.out.println("\n── " + emp.get("fullName") + " ───────────────────────────────────");
		System.out.println("Department : " + emp.getOrDefault("department", "-"));
		System.out.println("Status     : " + emp.get("status"));
		System.out.println("\nAre you sure you want to deactivate this employee?");
		ConsoleFormatter.printSeparator();
		System.out.print("[Y] Yes, Deactivate  [B] Cancel: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"Y".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		ApiResponse<Map<String, Object>> deactivateResponse = apiClient.put(
				"/api/admin/employees/" + idInput + "/deactivate",
				Map.of(),
				new TypeReference<>() {});

		if (deactivateResponse.isSuccessful()) {
			System.out.println("\nEmployee deactivated. ✓");
		} else {
			System.out.println("\n✗ " + deactivateResponse.getErrorMessage());
		}
	}

	// ── Manage Skills ──────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void manageEmployeeSkills() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MANAGE SKILLS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.print("Enter Employee ID: ");
		String employeeId = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> getResponse = apiClient.get(
				"/api/admin/employees/" + employeeId,
				new TypeReference<>() {});

		if (!getResponse.isSuccessful()) {
			System.out.println("\n✗ " + getResponse.getErrorMessage());
			return;
		}

		Map<String, Object> emp = (Map<String, Object>) getResponse.getBody().get("data");
		System.out.println("\n── " + emp.get("fullName") + " ───────────────────────────────────");

		boolean skillsRunning = true;

		while (skillsRunning) {
			List<Map<String, Object>> skills = fetchSkills(employeeId);
			printSkillList(skills);
			System.out.println("1. Add Skill\n2. Update Proficiency Level\n3. Remove Skill\n4. Back");
			System.out.print("\nEnter option: ");
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> addSkill(employeeId);
				case "2" -> updateSkillProficiency(employeeId, skills);
				case "3" -> removeSkill(employeeId, skills);
				case "4" -> skillsRunning = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> fetchSkills(String employeeId) {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/admin/employees/" + employeeId + "/skills",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			return List.of();
		}

		return (List<Map<String, Object>>) response.getBody().get("data");
	}

	private void printSkillList(List<Map<String, Object>> skills) {
		System.out.println("\nCurrent Skills:");
		if (skills.isEmpty()) {
			System.out.println("  (none)");
		} else {
			for (int i = 0; i < skills.size(); i++) {
				System.out.printf("  %d.  %-20s %s%n",
						i + 1,
						skills.get(i).get("skillName"),
						skills.get(i).get("proficiencyLevel"));
			}
		}
		ConsoleFormatter.printSeparator();
	}

	private void addSkill(String employeeId) {
		System.out.print("\nSkill Name        : ");
		String skillName = consoleInput.nextLine().trim();

		System.out.println("Proficiency Level : (1) Beginner  (2) Intermediate  (3) Advanced");
		System.out.print("Enter choice      : ");
		String levelChoice = consoleInput.nextLine().trim();
		String proficiency = resolveProficiencyLevel(levelChoice);

		Map<String, String> body = Map.of("skillName", skillName, "proficiencyLevel", proficiency);
		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/admin/employees/" + employeeId + "/skills",
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nSkill added. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	private void updateSkillProficiency(String employeeId, List<Map<String, Object>> skills) {
		if (skills.isEmpty()) {
			System.out.println("\n⚠ No skills to update.");
			return;
		}

		System.out.print("\nEnter skill number to update: ");
		int index = parseIndex(consoleInput.nextLine().trim(), skills.size());

		if (index < 0) {
			System.out.println("\n⚠ Invalid selection.");
			return;
		}

		System.out.println("New Proficiency Level : (1) Beginner  (2) Intermediate  (3) Advanced");
		System.out.print("Enter choice          : ");
		String proficiency = resolveProficiencyLevel(consoleInput.nextLine().trim());

		String skillName = String.valueOf(skills.get(index).get("skillName"));
		Map<String, String> body = Map.of("skillName", skillName, "proficiencyLevel", proficiency);
		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/admin/employees/" + employeeId + "/skills",
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nProficiency updated. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	private void removeSkill(String employeeId, List<Map<String, Object>> skills) {
		if (skills.isEmpty()) {
			System.out.println("\n⚠ No skills to remove.");
			return;
		}

		System.out.print("\nEnter skill number to remove: ");
		int index = parseIndex(consoleInput.nextLine().trim(), skills.size());

		if (index < 0) {
			System.out.println("\n⚠ Invalid selection.");
			return;
		}

		Object skillId = skills.get(index).get("skillId");
		ApiResponse<Map<String, Object>> response = apiClient.delete(
				"/api/admin/employees/" + employeeId + "/skills/" + skillId,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nSkill removed. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	// ── Assign Manager ─────────────────────────────────────────────

	private void assignManager() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("ASSIGN MANAGER");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.print("Employee User ID : ");
		String employeeId = consoleInput.nextLine().trim();

		System.out.print("Manager User ID  : ");
		String managerIdInput = consoleInput.nextLine().trim();

		int managerId;
		try {
			managerId = Integer.parseInt(managerIdInput);
		} catch (NumberFormatException e) {
			System.out.println("\n⚠ Invalid Manager ID.");
			return;
		}

		ConsoleFormatter.printSeparator();
		System.out.print("[S] Save  [B] Back: ");
		String choice = consoleInput.nextLine().trim().toUpperCase();

		if (!"S".equals(choice)) {
			System.out.println("\nCancelled.");
			return;
		}

		Map<String, Object> body = Map.of("managerId", managerId);
		ApiResponse<Map<String, Object>> response = apiClient.put(
				"/api/admin/employees/" + employeeId + "/assign-manager",
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\nManager assigned successfully. ✓");
		} else {
			System.out.println("\n✗ " + response.getErrorMessage());
		}
	}

	// ── Helpers ────────────────────────────────────────────────────

	private String resolveProficiencyLevel(String choice) {
		return switch (choice) {
			case "1" -> "BEGINNER";
			case "3" -> "ADVANCED";
			default -> "INTERMEDIATE";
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

	private void printMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MANAGE EMPLOYEES");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. View All Employees");
		System.out.println("2. Update Employee");
		System.out.println("3. Deactivate Employee");
		System.out.println("4. Manage Employee Skills");
		System.out.println("5. Assign Manager");
		System.out.println("6. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}
}
