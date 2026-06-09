package com.prm.client.screen.admin;

import com.prm.client.api.ApiClient;
import com.prm.client.api.ApiResponse;
import com.prm.client.util.ConsoleFormatter;
import com.fasterxml.jackson.core.type.TypeReference;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Screen 3.3 — View All Allocations (Admin).
 * Displays a table of all active allocations company-wide.
 */
public class ViewAllocationsScreen {

	private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

	private final Scanner consoleInput;
	private final ApiClient apiClient;

	public ViewAllocationsScreen(Scanner consoleInput, ApiClient apiClient) {
		this.consoleInput = consoleInput;
		this.apiClient = apiClient;
	}

	@SuppressWarnings("unchecked")
	public void display() {
		ApiResponse<Map<String, Object>> response = apiClient.get(
				"/api/admin/allocations",
				new TypeReference<>() {});

		if (!response.isSuccessful()) {
			System.out.println("\n✗ " + response.getErrorMessage());
			return;
		}

		List<Map<String, Object>> allocations = (List<Map<String, Object>>) response.getBody().get("data");
		printAllocationTable(allocations);

		System.out.print("\n[B] Back: ");
		consoleInput.nextLine();
	}

	private void printAllocationTable(List<Map<String, Object>> allocations) {
		ConsoleFormatter.printBlankLine();
		ConsoleFormatter.printBoxTop();
		ConsoleFormatter.printBoxLine("ALL ALLOCATIONS");
		ConsoleFormatter.printBoxBottom();
		ConsoleFormatter.printBlankLine();
		System.out.printf("%-20s %-22s %-6s %-12s %-12s%n",
				"Employee", "Project", "%", "From", "To");
		ConsoleFormatter.printSeparator();

		for (Map<String, Object> a : allocations) {
			System.out.printf("%-20s %-22s %-6s %-12s %-12s%n",
					a.getOrDefault("employeeName", "-"),
					a.getOrDefault("projectName", "-"),
					a.getOrDefault("utilisationPercentage", "-") + "%",
					formatDate(String.valueOf(a.getOrDefault("fromDate", ""))),
					formatDate(String.valueOf(a.getOrDefault("toDate", ""))));
		}

		ConsoleFormatter.printSeparator();
		System.out.println("Total Active Allocations: " + allocations.size());
	}

	private String formatDate(String isoDate) {
		try {
			return LocalDate.parse(isoDate, DateTimeFormatter.ISO_LOCAL_DATE).format(DISPLAY_FORMAT);
		} catch (DateTimeParseException e) {
			return isoDate;
		}
	}
}
