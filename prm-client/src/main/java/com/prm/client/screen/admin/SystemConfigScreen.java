package com.prm.client.screen.admin;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 3.5 — System Configuration.
 * Allows Admin to view and update LLM, scheduler, and hours settings.
 */
public class SystemConfigScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public SystemConfigScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	@SuppressWarnings("unchecked")
	public void display() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/admin/system-config",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		Map<String, Object> config = (Map<String, Object>) response.getBody().get("data");
		boolean running = true;

		while (running) {
			printConfig(config);
			String option = consoleInput.nextLine().trim();

			switch (option) {
				case "1" -> config = updateApiKey(config);
				case "2" -> config = updateProvider(config);
				case "3" -> config = updateSchedulerInterval(config);
				case "4" -> config = updateMaxWeeklyHours(config);
				case "5" -> running = false;
				default -> System.out.println("\n⚠ Invalid option.\n");
			}
		}
	}

	private void printConfig(Map<String, Object> config) {
		String apiKey = config.get("llmApiKey") != null ? "****************************" : "(not set)";
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("SYSTEM CONFIGURATION");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("Current Settings:");
		System.out.printf("  %-22s:  %s%n", "LLM Provider", config.getOrDefault("llmProvider", "-"));
		System.out.printf("  %-22s:  %s%n", "LLM API Key", apiKey);
		System.out.printf("  %-22s:  %s hours%n", "Scheduler Interval", config.getOrDefault("schedulerIntervalHours", "-"));
		System.out.printf("  %-22s:  %s%n", "Max Weekly Hours", config.getOrDefault("maxWeeklyHours", "-"));
		ConsoleFormatter.printSeparator();
		System.out.println("1. Update LLM API Key");
		System.out.println("2. Change LLM Provider  (Gemini / Groq)");
		System.out.println("3. Update Scheduler Interval");
		System.out.println("4. Update Max Weekly Hours");
		System.out.println("5. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> updateApiKey(Map<String, Object> current) {
		System.out.print("\nNew LLM API Key: ");
		String newKey = consoleInput.nextLine().trim();

		Map<String, Object> body = buildUpdateBody(current);
		body.put("llmApiKey", newKey);
		return sendUpdate(body, current);
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> updateProvider(Map<String, Object> current) {
		System.out.print("\nNew LLM Provider (Gemini / Groq): ");
		String provider = consoleInput.nextLine().trim();

		Map<String, Object> body = buildUpdateBody(current);
		body.put("llmProvider", provider);
		return sendUpdate(body, current);
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> updateSchedulerInterval(Map<String, Object> current) {
		System.out.print("\nNew Scheduler Interval (hours, 1-24): ");
		String input = consoleInput.nextLine().trim();

		try {
			int hours = Integer.parseInt(input);
			Map<String, Object> body = buildUpdateBody(current);
			body.put("schedulerIntervalHours", hours);
			return sendUpdate(body, current);
		} catch (NumberFormatException e) {
			System.out.println("\n⚠ Invalid number.");
			return current;
		}
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> updateMaxWeeklyHours(Map<String, Object> current) {
		System.out.print("\nNew Max Weekly Hours (1-80): ");
		String input = consoleInput.nextLine().trim();

		try {
			int hours = Integer.parseInt(input);
			Map<String, Object> body = buildUpdateBody(current);
			body.put("maxWeeklyHours", hours);
			return sendUpdate(body, current);
		} catch (NumberFormatException e) {
			System.out.println("\n⚠ Invalid number.");
			return current;
		}
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> sendUpdate(Map<String, Object> body, Map<String, Object> fallback) {
		ApiResponse<Map<String, Object>> response = apiClient.put(
				"/api/admin/system-config",
				body,
				new TypeReference<>() {});

		if (response.isSuccessful()) {
			System.out.println("\n✓ System configuration updated.");
			return (Map<String, Object>) response.getBody().get("data");
		}

		System.out.println("\n✗ " + response.getErrorMessage());
		return fallback;
	}

	private Map<String, Object> buildUpdateBody(Map<String, Object> current) {
		Map<String, Object> body = new HashMap<>();
		body.put("llmProvider", current.getOrDefault("llmProvider", "Gemini"));
		body.put("llmApiKey", current.get("llmApiKey"));
		body.put("schedulerIntervalHours", current.getOrDefault("schedulerIntervalHours", 4));
		body.put("maxWeeklyHours", current.getOrDefault("maxWeeklyHours", 40));
		return body;
	}
}
