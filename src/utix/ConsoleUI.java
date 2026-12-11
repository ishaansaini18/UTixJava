package utix;

import java.io.*;
import java.util.*;
import org.jline.reader.*;
import org.jline.terminal.*;

class ConsoleUI {
    private static final Scanner INPUT = new Scanner(System.in);
    private static final Console CONSOLE = System.console();
    private static Terminal passwordTerminal;
    private static final LineReader passwordReader = createPasswordReader();

    static final String GREEN = "\u001B[92m";
    static final String RED = "\u001B[91m";
    static final String YELLOW = "\u001B[93m";
    static final String CYAN = "\u001B[96m";
    static final String DIM = "\u001B[90m";
    private static final String RESET = "\u001B[0m";
    static final String[] CATEGORIES = {"Technical", "Cultural", "Sports", "Workshops"};
    private static final boolean ANSI_ENABLED = supportsAnsi();

    static void banner() {
        String rule = "------------------------------------------------------------";
        System.out.println();
        System.out.println("  " + paint(rule, CYAN));
        System.out.println("                 " + paint("UTIX", RED));
        System.out.println("       " + paint("CHITKARA UNIVERSITY  |  CAMPUS EVENTS", CYAN));
        System.out.println("       " + paint("DISCOVER  |  BOOK  |  EXPERIENCE", YELLOW));
        System.out.println("  " + paint(rule, CYAN));
        System.out.println();
    }

    static String ask(String prompt) {
        if (CONSOLE != null) {
            String value = CONSOLE.readLine("%s: ", paint(prompt, YELLOW));
            return value == null ? "" : value.trim();
        }
        System.out.print("  " + paint(prompt, YELLOW) + ": ");
        if (!INPUT.hasNextLine()) throw new InputEnded();
        return INPUT.nextLine().trim();
    }

    static char[] hiddenPassword(String prompt) {
        if (passwordReader == null) {
            error("A supported terminal is required for masked password input. Run UTix from the VS Terminal.");
            return null;
        }
        try {
            return passwordReader.readLine("  " + paint(prompt, YELLOW) + ": ", '*').toCharArray();
        } catch (RuntimeException e) {
            error("Could not read password input. Please try again.");
            return null;
        }
    }

    private static LineReader createPasswordReader() {
        try {
            passwordTerminal = TerminalBuilder.builder().system(true).jna(true).build();
            return LineReaderBuilder.builder().terminal(passwordTerminal).build();
        } catch (IOException | RuntimeException e) {
            passwordTerminal = null;
            return null;
        }
    }

    static void success(String message) { System.out.println(paint("SUCCESS  " + message, GREEN)); }
    static void error(String message) { System.out.println(paint("ERROR    " + message, RED)); }
    static void warning(String message) { System.out.println(paint("NOTICE   " + message, YELLOW)); }
    static void info(String message) { System.out.println(paint(message, CYAN)); }
    static void menuOption(String number, String title) { System.out.println("    " + paint("[" + number + "]", CYAN) + "  " + title); }

    static void heading(String title) {
        String rule = "----------------------------------------------------------------";
        System.out.println();
        System.out.println("  " + paint(rule, DIM));
        System.out.println("  " + paint(title, CYAN));
        System.out.println("  " + paint(rule, DIM));
        System.out.println();
    }

    static void clearScreen() {
        if (ANSI_ENABLED) System.out.print("\u001B[2J\u001B[H");
    }

    static void pause() {
        System.out.println();
        String prompt = paint("Press Enter to return to the main menu.", YELLOW);
        if (CONSOLE != null) CONSOLE.readLine("%s", prompt);
        else {
            System.out.println(prompt);
            if (!INPUT.hasNextLine()) throw new InputEnded();
            INPUT.nextLine();
        }
    }

    static boolean confirm(String prompt) {
        return "Y".equalsIgnoreCase(ask(prompt + " Y/N"));
    }

    static int number(String value) {
        try { return Integer.parseInt(value); }
        catch (NumberFormatException e) { return -1; }
    }

    static String required(String label) {
        while (true) {
            String value = ask(label).trim();
            if (!value.isEmpty()) return value;
            error(label + " is required.");
        }
    }

    static String chooseCategory() {
        while (true) {
            System.out.println("  1. Technical  2. Cultural  3. Sports  4. Workshops");
            int choice = number(ask("Category number"));
            if (choice >= 1 && choice <= CATEGORIES.length) return CATEGORIES[choice - 1];
            error("Choose 1, 2, 3, or 4.");
        }
    }

    static String dateInput(String prompt) {
        while (true) {
            String value = ask(prompt);
            if (validDate(value)) return toDatabaseDate(value);
            error("Enter a valid calendar date as DD-MM-YYYY.");
        }
    }

    static String timeInput(String prompt) {
        while (true) {
            String value = ask(prompt);
            if (value.length() == 5 && value.charAt(2) == ':'
                    && digits(value.substring(0, 2)) && digits(value.substring(3, 5))
                    && Integer.parseInt(value.substring(0, 2)) < 24
                    && Integer.parseInt(value.substring(3, 5)) < 60) return value;
            error("Enter a valid 24-hour time such as 09:30 or 18:00.");
        }
    }

    static boolean validDate(String value) {
        if (value.length() != 10 || value.charAt(2) != '-' || value.charAt(5) != '-') return false;
        if (!digits(value.substring(0, 2)) || !digits(value.substring(3, 5)) || !digits(value.substring(6, 10))) return false;
        try {
            int day = Integer.parseInt(value.substring(0, 2));
            int month = Integer.parseInt(value.substring(3, 5));
            int year = Integer.parseInt(value.substring(6, 10));
            if (year < 1 || month < 1 || month > 12) return false;
            int[] monthLengths = {31, leapYear(year) ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
            return day >= 1 && day <= monthLengths[month - 1];
        } catch (NumberFormatException e) {
            return false;
        }
    }

    static String toDatabaseDate(String value) {
        return value.substring(6, 10) + "-" + value.substring(3, 5) + "-" + value.substring(0, 2);
    }

    static String displayDate(String databaseDate) {
        if (databaseDate == null || databaseDate.length() != 10) return databaseDate;
        return databaseDate.substring(8, 10) + "-" + databaseDate.substring(5, 7) + "-" + databaseDate.substring(0, 4);
    }

    private static boolean digits(String value) {
        if (value.isEmpty()) return false;
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) < '0' || value.charAt(i) > '9') return false;
        }
        return true;
    }

    private static boolean leapYear(int year) {
        return year % 400 == 0 || year % 4 == 0 && year % 100 != 0;
    }

    private static boolean supportsAnsi() {
        if (System.getenv("NO_COLOR") != null) return false;
        if (System.getenv("UTIX_ANSI") != null || System.getenv("WT_SESSION") != null || System.getenv("ANSICON") != null) return true;
        if ("ON".equalsIgnoreCase(System.getenv("ConEmuANSI"))) return true;
        String term = System.getenv("TERM");
        return term != null && !term.isEmpty() && !"dumb".equalsIgnoreCase(term);
    }

    static String paint(String value, String color) {
        return ANSI_ENABLED ? color + value + RESET : value;
    }

    static void logout() {
        Main.role = "";
        Main.accountId = 0;
        Main.accountName = "";
        Main.accountEmail = "";
        Main.currentAccount = null;
        success("You are signed out. Returning to the public menu.");
    }

    static void closeInput() {
        INPUT.close();
        if (passwordTerminal != null) {
            try { passwordTerminal.close(); }
            catch (IOException | RuntimeException ignored) { }
        }
    }
}
