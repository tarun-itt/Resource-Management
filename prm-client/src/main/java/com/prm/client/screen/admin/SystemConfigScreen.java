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
 * Screen 3.5 — System Configuration.
 * Split into two sections:
 *   (A) LLM Providers — list, activate, update key/URL, add new
 *   (B) Operational settings — scheduler interval, max weekly hours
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
		boolean running = true;
		while (running) {
			printMainMenu();
			switch (consoleInput.nextLine().trim()) {
				case "1" -> manageProviders();
				case "2" -> updateOperationalSettings();
				case "3" -> running = false;
				default  -> System.out.println("\n\u26a0 Invalid option.\n");
			}
		}
	}

	// ── Main Menu ────────────────────────────────────────────────────

	private void printMainMenu() {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("SYSTEM CONFIGURATION");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.println("1. Manage LLM Providers");
		System.out.println("2. Operational Settings  (scheduler / max hours)");
		System.out.println("3. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}

	// ── Section A: LLM Providers ─────────────────────────────────────

	@SuppressWarnings("unchecked")
	private void manageProviders() {
		boolean running = true;
		while (running) {
			List<Map<String, Object>> providers = fetchProviders();
			if (providers == null) return;

			printProviderList(providers);
			System.out.println((providers.size() + 1) + ". Add New Provider");
			System.out.println((providers.size() + 2) + ". Back");
			ConsoleFormatter.printBlankLine();
			System.out.print("Select a provider to manage, or choose an option: ");

			String input = consoleInput.nextLine().trim();
			int backOption = providers.size() + 2;
			int addOption  = providers.size() + 1;

			if (input.equals(String.valueOf(backOption))) {
				running = false;
			} else if (input.equals(String.valueOf(addOption))) {
				addProvider();
			} else {
				try {
					int idx = Integer.parseInt(input) - 1;
					if (idx >= 0 && idx < providers.size()) {
						manageOneProvider(providers.get(idx));
					} else {
						System.out.println("\n\u26a0 Invalid option.\n");
					}
				} catch (NumberFormatException e) {
					System.out.println("\n\u26a0 Invalid option.\n");
				}
			}
		}
	}

	private void printProviderList(List<Map<String, Object>> providers) {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("LLM PROVIDERS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		for (int i = 0; i < providers.size(); i++) {
			Map<String, Object> p = providers.get(i);
			boolean active     = Boolean.TRUE.equals(p.get("active"));
			boolean hasKey     = Boolean.TRUE.equals(p.get("apiKeyConfigured"));
			String  baseUrl    = p.get("baseUrl") != null ? String.valueOf(p.get("baseUrl")) : "(not set)";
			String  activeTag  = active ? " [ACTIVE]" : "";
			String  keyStatus  = hasKey ? "Key: configured" : "Key: NOT SET";
			System.out.printf("  %d. %-12s%s%n", i + 1, p.get("name") + activeTag, "");
			System.out.printf("       URL : %s%n", baseUrl);
			System.out.printf("       %-20s%n", keyStatus);
		}
		ConsoleFormatter.printSeparator();
	}

	@SuppressWarnings("unchecked")
	private void manageOneProvider(Map<String, Object> provider) {
		Integer id   = (Integer) provider.get("id");
		String  name = String.valueOf(provider.get("name"));
		boolean active = Boolean.TRUE.equals(provider.get("active"));

		ConsoleFormatter.printBlankLine();
		System.out.println("Managing: " + name + (active ? " [ACTIVE]" : ""));
		if (!active) System.out.println("  1. Activate this provider");
		System.out.println("  " + (active ? 1 : 2) + ". Update API Key");
		System.out.println("  " + (active ? 2 : 3) + ". Update Base URL");
		System.out.println("  " + (active ? 3 : 4) + ". Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
		String choice = consoleInput.nextLine().trim();

		if (!active) {
			switch (choice) {
				case "1" -> activateProvider(id, name);
				case "2" -> updateProviderKey(id, name, provider);
				case "3" -> updateProviderUrl(id, name, provider);
				case "4" -> { /* back */ }
				default  -> System.out.println("\n\u26a0 Invalid option.\n");
			}
		} else {
			switch (choice) {
				case "1" -> updateProviderKey(id, name, provider);
				case "2" -> updateProviderUrl(id, name, provider);
				case "3" -> { /* back */ }
				default  -> System.out.println("\n\u26a0 Invalid option.\n");
			}
		}
	}

	private void activateProvider(Integer id, String name) {
		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/admin/llm-providers/" + id + "/activate",
				null,
				new TypeReference<>() {});
		if (response.isSuccessful()) System.out.println("\n\u2713 " + name + " is now the active provider.\n");
		else System.out.println("\n\u2717 " + response.getErrorMessage());
	}

	private void updateProviderKey(Integer id, String name, Map<String, Object> current) {
		System.out.print("\nNew API Key for " + name + ": ");
		String key = consoleInput.nextLine().trim();
		if (key.isBlank()) { System.out.println("\u26a0 No changes made."); return; }

		Map<String, Object> body = new HashMap<>();
		body.put("apiKey", key);
		sendProviderUpdate(id, body);
	}

	private void updateProviderUrl(Integer id, String name, Map<String, Object> current) {
		System.out.println("\nBase URL for " + name + " (leave blank to clear):");
		System.out.println("  Example: http://192.168.1.100:11434  (for self-hosted Ollama)");
		System.out.print("  URL: ");
		String url = consoleInput.nextLine().trim();

		Map<String, Object> body = new HashMap<>();
		body.put("baseUrl", url);
		sendProviderUpdate(id, body);
	}

	private void sendProviderUpdate(Integer id, Map<String, Object> body) {
		ApiResponse<Map<String, Object>> response = apiClient.put(
				"/api/admin/llm-providers/" + id,
				body,
				new TypeReference<>() {});
		if (response.isSuccessful()) System.out.println("\n\u2713 Provider updated.\n");
		else System.out.println("\n\u2717 " + response.getErrorMessage());
	}

	private void addProvider() {
		System.out.print("\nProvider Name (e.g. Claude, Mistral): ");
		String name = consoleInput.nextLine().trim();
		if (name.isBlank()) { System.out.println("\u26a0 Name cannot be blank."); return; }

		System.out.print("Base URL (optional, leave blank to skip): ");
		String url = consoleInput.nextLine().trim();
		System.out.print("API Key  (optional, leave blank to skip): ");
		String key = consoleInput.nextLine().trim();

		Map<String, Object> body = new HashMap<>();
		body.put("name", name);
		if (!url.isBlank()) body.put("baseUrl", url);
		if (!key.isBlank()) body.put("apiKey", key);

		ApiResponse<Map<String, Object>> response = apiClient.post(
				"/api/admin/llm-providers", body, new TypeReference<>() {});
		if (response.isSuccessful()) System.out.println("\n\u2713 Provider \"" + name + "\" added.\n");
		else System.out.println("\n\u2717 " + response.getErrorMessage());
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> fetchProviders() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/admin/llm-providers", new TypeReference<>() {});
		if (!response.isSuccessful()) {
			System.out.println("\n\u2717 " + response.getErrorMessage());
			return null;
		}
		return (List<Map<String, Object>>) response.getBody().get("data");
	}

	// ── Section B: Operational Settings ──────────────────────────────

	@SuppressWarnings("unchecked")
	private void updateOperationalSettings() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/admin/system-config", new TypeReference<>() {});
		if (!response.isSuccessful()) { System.out.println("\n\u2717 " + response.getErrorMessage()); return; }

		Map<String, Object> config = (Map<String, Object>) response.getBody().get("data");
		boolean running = true;

		while (running) {
			printOperationalSettings(config);
			switch (consoleInput.nextLine().trim()) {
				case "1" -> config = updateSchedulerInterval(config);
				case "2" -> config = updateMaxWeeklyHours(config);
				case "3" -> running = false;
				default  -> System.out.println("\n\u26a0 Invalid option.\n");
			}
		}
	}

	private void printOperationalSettings(Map<String, Object> config) {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("OPERATIONAL SETTINGS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.printf("  %-24s:  %s hours%n", "Scheduler Interval", config.getOrDefault("schedulerIntervalHours", "-"));
		System.out.printf("  %-24s:  %s hours%n", "Max Weekly Hours",   config.getOrDefault("maxWeeklyHours", "-"));
		ConsoleFormatter.printSeparator();
		System.out.println("1. Update Scheduler Interval");
		System.out.println("2. Update Max Weekly Hours");
		System.out.println("3. Back");
		ConsoleFormatter.printBlankLine();
		System.out.print("Enter option: ");
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> updateSchedulerInterval(Map<String, Object> current) {
		System.out.print("\nNew Scheduler Interval (hours, 1-24): ");
		try {
			int hours = Integer.parseInt(consoleInput.nextLine().trim());
			Map<String, Object> body = new HashMap<>();
			body.put("schedulerIntervalHours", hours);
			body.put("maxWeeklyHours", current.getOrDefault("maxWeeklyHours", 40));
			return sendSettingsUpdate(body, current);
		} catch (NumberFormatException e) {
			System.out.println("\n\u26a0 Invalid number.");
			return current;
		}
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> updateMaxWeeklyHours(Map<String, Object> current) {
		System.out.print("\nNew Max Weekly Hours (1-80): ");
		try {
			int hours = Integer.parseInt(consoleInput.nextLine().trim());
			Map<String, Object> body = new HashMap<>();
			body.put("schedulerIntervalHours", current.getOrDefault("schedulerIntervalHours", 4));
			body.put("maxWeeklyHours", hours);
			return sendSettingsUpdate(body, current);
		} catch (NumberFormatException e) {
			System.out.println("\n\u26a0 Invalid number.");
			return current;
		}
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> sendSettingsUpdate(Map<String, Object> body, Map<String, Object> fallback) {
		ApiResponse<Map<String, Object>> response = apiClient.put(
				"/api/admin/system-config", body, new TypeReference<>() {});
		if (response.isSuccessful()) {
			System.out.println("\n\u2713 Settings updated.");
			return (Map<String, Object>) response.getBody().get("data");
		}
		System.out.println("\n\u2717 " + response.getErrorMessage());
		return fallback;
	}
}
