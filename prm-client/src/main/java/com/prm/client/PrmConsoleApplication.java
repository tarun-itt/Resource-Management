package com.prm.client;

import com.prm.client.screen.LoginScreen;
import com.prm.client.api.ApiClient;

import java.util.Scanner;

/**
 * Entry point for the PRM Console Application.
 * This is the client that connects to the PRM REST API server.
 */
public class PrmConsoleApplication {

    private static final String DEFAULT_SERVER_URL = "http://localhost:8080";

    public static void main(String[] arguments) {
        String serverBaseUrl = resolveServerUrl(arguments);
        Scanner consoleInput = new Scanner(System.in);
        ApiClient apiClient = new ApiClient(serverBaseUrl);

        System.out.println("Connecting to PRM Server at: " + serverBaseUrl);

        LoginScreen loginScreen = new LoginScreen(consoleInput, apiClient);
        loginScreen.display();

        consoleInput.close();
    }

    /**
     * Resolve the server URL from command-line arguments or fall back to default.
     */
    private static String resolveServerUrl(String[] arguments) {
        if (arguments.length > 0) {
            return arguments[0];
        }
        return DEFAULT_SERVER_URL;
    }
}
