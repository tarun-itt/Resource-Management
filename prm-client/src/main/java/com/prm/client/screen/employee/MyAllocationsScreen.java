package com.prm.client.screen.employee;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 5.3 — My Allocations.
 * Displays all active allocations for the logged-in employee:
 * project, utilisation %, and date range.
 */
public class MyAllocationsScreen {

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public MyAllocationsScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	@SuppressWarnings("unchecked")
	public void display() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/employee/allocations",
				new TypeReference<>() {});

		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("MY ALLOCATIONS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();

		if (!response.isSuccessful()) {
			System.out.println("  ✗ " + response.getErrorMessage());
			System.out.print("\n[B] Back: ");
			consoleInput.nextLine();
			return;
		}

		List<Map<String, Object>> allocations = (List<Map<String, Object>>) response.getBody().get("data");

		if (allocations == null || allocations.isEmpty()) {
			System.out.println("  You have no active allocations.");
		} else {
			System.out.printf("  %-6s %-26s %-8s %-12s %-12s%n",
					"ID", "Project", "Util%", "From", "To");
			ConsoleFormatter.printSeparator();

			int totalUtil = 0;
			for (Map<String, Object> a : allocations) {
				int util = ((Number) a.getOrDefault("utilisationPercentage", 0)).intValue();
				totalUtil += util;
				System.out.printf("  %-6s %-26s %-8s %-12s %-12s%n",
						a.get("allocationId"),
						a.get("projectName"),
						util + "%",
						a.get("fromDate"),
						a.getOrDefault("toDate", "Open"));
			}
			ConsoleFormatter.printSeparator();
			System.out.printf("  Total allocations: %d   |   Combined utilisation: %d%%%n",
					allocations.size(), totalUtil);

			if (totalUtil > 100) {
				System.out.println("\n  ⚠ WARNING: Your total utilisation exceeds 100%.");
			}
		}

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}
}
