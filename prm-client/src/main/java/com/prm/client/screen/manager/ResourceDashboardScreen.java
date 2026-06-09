package com.prm.client.screen.manager;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 4.1 — Resource Dashboard.
 * Shows the manager's direct team split into bench and active employees.
 * Supports drill-down to a single employee's detail view.
 */
public class ResourceDashboardScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public ResourceDashboardScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> viewDashboard();
				case "2" -> viewEmployeeDetail();
				case "3" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	private void printMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("RESOURCE DASHBOARD");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. View Team Dashboard");
		System.out.println("2. View Employee Detail");
		System.out.println("3. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}

	// ── View Team Dashboard ────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewDashboard() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/manager/dashboard",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
		List<Map<String, Object>> bench  = (List<Map<String, Object>>) data.get("benchEmployees");
		List<Map<String, Object>> active = (List<Map<String, Object>>) data.get("activeEmployees");

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("TEAM OVERVIEW");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		int totalBench  = bench  != null ? bench.size()  : 0;
		int totalActive = active != null ? active.size() : 0;
		System.out.printf("Total Team: %d   |   Active: %d   |   Bench: %d%n",
				totalBench + totalActive, totalActive, totalBench);
		ConsoleFormatter.printSeparator();

		if (active != null && !active.isEmpty()) {
			System.out.println("\n  ACTIVE EMPLOYEES");
			System.out.printf("  %-6s %-22s %-15s %-8s%n", "ID", "Name", "Department", "Util%");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> emp : active) {
				System.out.printf("  %-6s %-22s %-15s %-8s%n",
						emp.get("employeeId"),
						emp.get("name"),
						emp.getOrDefault("department", "-"),
						emp.get("currentUtilisation") + "%");
			}
		}

		if (bench != null && !bench.isEmpty()) {
			System.out.println("\n  BENCH EMPLOYEES");
			System.out.printf("  %-6s %-22s %-15s %-20s%n", "ID", "Name", "Department", "Skills");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> emp : bench) {
				List<?> skills = (List<?>) emp.getOrDefault("skills", List.of());
				String skillStr = skills.isEmpty() ? "-" : String.join(", ", skills.stream()
						.map(Object::toString).toList());
				System.out.printf("  %-6s %-22s %-15s %-20s%n",
						emp.get("employeeId"),
						emp.get("name"),
						emp.getOrDefault("department", "-"),
						skillStr.length() > 20 ? skillStr.substring(0, 18) + ".." : skillStr);
			}
		}

		ConsoleFormatter.printSeparator();
		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	// ── View Employee Detail ───────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewEmployeeDetail() {
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter Employee ID: ");
		String idInput = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/manager/dashboard/employees/" + idInput,
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		Map<String, Object> detail = (Map<String, Object>) response.getBody().get("data");

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("EMPLOYEE DETAIL");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.println("  Name        : " + detail.get("fullName"));
		System.out.println("  Department  : " + detail.getOrDefault("department", "-"));
		System.out.println("  Designation : " + detail.getOrDefault("designation", "-"));
		System.out.println("  Email       : " + detail.getOrDefault("email", "-"));
		System.out.println("  Status      : " + detail.get("status"));
		ConsoleFormatter.printSeparator();

		List<Map<String, Object>> skills = (List<Map<String, Object>>) detail.getOrDefault("skills", List.of());
		if (!skills.isEmpty()) {
			System.out.println("  SKILLS");
			System.out.printf("  %-20s %-12s%n", "Skill", "Proficiency");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> s : skills) {
				System.out.printf("  %-20s %-12s%n", s.get("skillName"), s.get("proficiencyLevel"));
			}
			ConsoleFormatter.printSeparator();
		}

		List<Map<String, Object>> allocations = (List<Map<String, Object>>) detail.getOrDefault("activeAllocations", List.of());
		if (!allocations.isEmpty()) {
			System.out.println("  ACTIVE ALLOCATIONS");
			System.out.printf("  %-6s %-22s %-8s %-12s %-12s%n",
					"ID", "Project", "Util%", "From", "To");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> a : allocations) {
				System.out.printf("  %-6s %-22s %-8s %-12s %-12s%n",
						a.get("allocationId"),
						a.get("projectName"),
						a.get("utilisationPercentage") + "%",
						a.get("fromDate"),
						a.getOrDefault("toDate", "-"));
			}
			ConsoleFormatter.printSeparator();
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}
}
