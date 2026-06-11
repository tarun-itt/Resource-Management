package com.prm.client.screen.manager;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 4.5 — AI Assistant.
 * Two capabilities:
 *   1. Skill Match  — describe a resource need in plain English; get AI-ranked
 *                     suggestions from the manager's own team roster.
 *   2. Risk Summary — select one of the manager's projects; get an AI-generated
 *                     plain-English health paragraph.
 */
public class AiAssistantScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public AiAssistantScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	public void display() {
		boolean running = true;

		while (running) {
			printMenu();
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> skillMatch();
				case "2" -> riskSummary();
				case "3" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	private void printMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("AI ASSISTANT");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. Skill Match    — Find best employees for a project requirement");
		System.out.println("2. Risk Summary   — Get a health analysis for a project");
		System.out.println("3. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}

	// ── Skill Match ────────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	public void skillMatch() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("SKILL MATCH");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("  Describe your project requirement in plain English:");
		System.out.print("  > ");
		String query = consoleInput.nextLine().trim();

		if (query.isEmpty()) {
			System.out.println("\n✗ Query cannot be empty.");
			return;
		}

		System.out.println("\n  Searching... (calling AI)");
		ConsoleFormatter.printSeparator();

		Map<String, Object> body = new HashMap<>();
		body.put("query", query);

		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/manager/ai/skill-match",
				body,
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
		} else {
			Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
			String result   = String.valueOf(data.get("result"));
			String provider = String.valueOf(data.get("provider"));

			ConsoleFormatter.printBlankLine();
			ConsoleFormatter.printBoxTop();
			ConsoleFormatter.printBoxLine("AI RESULTS  |  Provider: " + provider);
			ConsoleFormatter.printBoxBottom();
			ConsoleFormatter.printBlankLine();
			System.out.println(result);
			ConsoleFormatter.printSeparator();
			System.out.println("  Note: These are AI-generated suggestions. Always verify before allocating.");
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	// ── Risk Summary ───────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	public void riskSummary() {
		// First show the manager's projects so they can pick one
		ApiResponse<Map<String, Object>> projectsResp = apiClient.get(
				"/api/manager/projects",
				new TypeReference<>() {});

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("RISK SUMMARY");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		if (!projectsResp.isSuccessful()) {
			System.out.println("  ✗ Could not load projects: " + projectsResp.getErrorMessage());
			System.out.print("\n[B] Back: ");
			consoleInput.nextLine();
			return;
		}

		List<Map<String, Object>> projects =
				(List<Map<String, Object>>) projectsResp.getBody().get("data");

		if (projects == null || projects.isEmpty()) {
			System.out.println("  No projects found.");
			System.out.print("\n[B] Back: ");
			consoleInput.nextLine();
			return;
		}

		System.out.println("  Select project:");
		for (int i = 0; i < projects.size(); i++) {
			Map<String, Object> p = projects.get(i);
			System.out.printf("  %d.  %-26s %s%n",
					i + 1, p.get("name"), p.getOrDefault("health", ""));
		}

		ConsoleFormatter.printBlankLine();
		System.out.print("  Enter project number: ");
		String choice = consoleInput.nextLine().trim();

		int idx;
		try {
			idx = Integer.parseInt(choice) - 1;
		} catch (NumberFormatException e) {
			System.out.println("\n✗ Invalid selection.");
			return;
		}

		if (idx < 0 || idx >= projects.size()) {
			System.out.println("\n✗ Selection out of range.");
			return;
		}

		Object projectId = projects.get(idx).get("projectId");
		String projectName = String.valueOf(projects.get(idx).get("name"));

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
