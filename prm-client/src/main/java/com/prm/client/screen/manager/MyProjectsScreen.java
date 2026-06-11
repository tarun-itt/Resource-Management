package com.prm.client.screen.manager;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 4.3 — My Projects.
 * Lists all projects owned by the authenticated manager and supports
 * a detailed drill-down with milestones, allocations, and risk flags.
 */
public class MyProjectsScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public MyProjectsScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> viewAllProjects();
				case "2" -> viewProjectDetail();
				case "3" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	private void printMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MY PROJECTS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. View All My Projects");
		System.out.println("2. View Project Detail");
		System.out.println("3. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}

	// ── View All Projects ──────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewAllProjects() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/manager/projects",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		List<Map<String, Object>> projects = (List<Map<String, Object>>) response.getBody().get("data");

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MY PROJECTS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		if (projects == null || projects.isEmpty()) {
			System.out.println("  No projects found.");
		} else {
			System.out.printf("  %-6s %-24s %-12s %-8s  SP Done/Total%n",
					"ID", "Name", "Status", "Health");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> p : projects) {
				int spDone  = ((Number) p.getOrDefault("spDone", 0)).intValue();
				int spTotal = ((Number) p.getOrDefault("totalStoryPoints", 0)).intValue();
				System.out.printf("  %-6s %-24s %-12s %-8s  %d/%d%n",
						p.get("projectId"),
						p.get("name"),
						p.get("status"),
						p.getOrDefault("health", "-"),
						spDone, spTotal);
			}
			ConsoleFormatter.printSeparator();
			System.out.println("  Total: " + projects.size());
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	// ── View Project Detail ────────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void viewProjectDetail() {
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter Project ID: ");
		String projectId = consoleInput.nextLine().trim();

		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/manager/projects/" + projectId,
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		Map<String, Object> detail = (Map<String, Object>) response.getBody().get("data");

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("PROJECT DETAIL");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		System.out.println("  Name        : " + detail.get("name"));
		System.out.println("  Description : " + detail.getOrDefault("description", "-"));
		System.out.println("  Status      : " + detail.get("status"));
		System.out.println("  Health      : " + detail.getOrDefault("health", "-"));
		System.out.println("  Start Date  : " + detail.get("startDate"));
		System.out.println("  End Date    : " + detail.getOrDefault("endDate", "-"));
		int spDone  = ((Number) detail.getOrDefault("spDone", 0)).intValue();
		int spTotal = ((Number) detail.getOrDefault("totalStoryPoints", 0)).intValue();
		System.out.println("  Story Points: " + spDone + " / " + spTotal + " done");
		ConsoleFormatter.printSeparator();

		// Risk flags
		List<String> riskFlags = (List<String>) detail.getOrDefault("riskFlags", List.of());
		if (!riskFlags.isEmpty()) {
			System.out.println("  ⚠ RISK FLAGS");
			for (String flag : riskFlags) {
				System.out.println("    • " + flag);
			}
			ConsoleFormatter.printSeparator();
		}

		// Milestones
		List<Map<String, Object>> milestones = (List<Map<String, Object>>) detail.getOrDefault("milestones", List.of());
		if (!milestones.isEmpty()) {
			System.out.println("  MILESTONES");
			System.out.printf("  %-6s %-24s %-12s %-6s %-10s%n",
					"ID", "Title", "Status", "SP", "Due");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> m : milestones) {
				boolean overdue = Boolean.TRUE.equals(m.get("overdue"));
				String overdueTag = overdue ? " !" : "";
				System.out.printf("  %-6s %-24s %-12s %-6s %-10s%s%n",
						m.get("milestoneId"),
						m.get("title"),
						m.get("status"),
						m.getOrDefault("storyPoints", "-"),
						m.getOrDefault("dueDate", "-"),
						overdueTag);
			}
			ConsoleFormatter.printSeparator();
		}

		// Allocations
		List<Map<String, Object>> allocations = (List<Map<String, Object>>) detail.getOrDefault("allocations", List.of());
		if (!allocations.isEmpty()) {
			System.out.println("  CURRENT ALLOCATIONS");
			System.out.printf("  %-6s %-22s %-8s %-12s%n",
					"ID", "Employee", "Util%", "From");
			ConsoleFormatter.printSeparator();
			for (Map<String, Object> a : allocations) {
				System.out.printf("  %-6s %-22s %-8s %-12s%n",
						a.get("allocationId"),
						a.get("employeeName"),
						a.get("utilisationPercentage") + "%",
						a.get("fromDate"));
			}
			ConsoleFormatter.printSeparator();
		}

		ConsoleFormatter.printSeparator();
		System.out.print("[A] Get AI Risk Summary     [B] Back: ");
		String action = consoleInput.nextLine().trim().toUpperCase();
		if ("A".equals(action)) {
			getAiRiskSummary(projectId, String.valueOf(detail.get("name")));
		}
	}

	@SuppressWarnings("unchecked")
	private void getAiRiskSummary(String projectId, String projectName) {
		System.out.println("\n  Generating AI summary...");
		ConsoleFormatter.printSeparator();

		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/manager/ai/risk-summary/" + projectId,
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
		} else {
			Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
			String result   = String.valueOf(data.get("result"));
			String provider = String.valueOf(data.get("provider"));

			ConsoleFormatter.printBlankLine();
			System.out.println("  ── AI Risk Summary — " + projectName + " ─────────────");
			ConsoleFormatter.printBlankLine();
			System.out.println(result);
			ConsoleFormatter.printBlankLine();
			ConsoleFormatter.printSeparator();
			System.out.println("  Note: AI-generated from milestone and timesheet data. Provider: " + provider);
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}
}
