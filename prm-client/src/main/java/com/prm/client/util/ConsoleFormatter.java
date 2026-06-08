package com.prm.client.util;

/**
 * Utility class for rendering consistent console UI elements
 * such as box borders, table separators, and formatted headers.
 */
public final class ConsoleFormatter {

    private static final int DEFAULT_BOX_WIDTH = 46;
    private static final String HORIZONTAL_LINE = "──────────────────────────────────────────────";

    private ConsoleFormatter() {
        // Utility class — prevent instantiation
    }

    /**
     * Print a top border for a screen box.
     */
    public static void printBoxTop() {
        System.out.println("╔══════════════════════════════════════════════╗");
    }

    /**
     * Print a bottom border for a screen box.
     */
    public static void printBoxBottom() {
        System.out.println("╚══════════════════════════════════════════════╝");
    }

    /**
     * Print a line of text padded inside a box border.
     */
    public static void printBoxLine(String text) {
        String paddedText = String.format("%-" + DEFAULT_BOX_WIDTH + "s", "    " + text);
        System.out.println("║" + paddedText + "║");
    }

    /**
     * Print a horizontal separator line for tables.
     */
    public static void printSeparator() {
        System.out.println(HORIZONTAL_LINE);
    }

    /**
     * Print an empty line for spacing.
     */
    public static void printBlankLine() {
        System.out.println();
    }
}
