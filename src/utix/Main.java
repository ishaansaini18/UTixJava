package utix;

import java.io.*;
import java.sql.*;

public class Main {
    static Connection db;
    static String dbUrl = "jdbc:mysql://localhost:3306/utix?useSSL=false&serverTimezone=UTC";
    static String dbUser;
    static String dbPassword;
    static String role = "";
    static int accountId;
    static String accountName = "";
    static String accountEmail = "";
    static AccountProfile currentAccount;

    public static void main(String[] args) {
        ConsoleUI.clearScreen();
        ConsoleUI.banner();
        ConsoleUI.info("Connecting to MySQL...");
        try {
            loadConfig();
            if (dbUser == null || dbPassword == null) {
                ConsoleUI.error("Database settings are missing. Copy config.example.properties to config.local.properties and enter your local MySQL user and password.");
                return;
            }
            db = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
            checkSchema();
            ConsoleUI.success("Connected to the UTix MySQL database.");
            UtixApplication.run();
        } catch (SQLException e) {
            showConnectionError(e);
        } catch (InputEnded e) {
            ConsoleUI.info("Console input ended. UTix has closed safely.");
        } finally {
            if (db != null) {
                try { db.close(); }
                catch (SQLException e) { ConsoleUI.error("Database connection closed with an error."); }
            }
            ConsoleUI.closeInput();
        }
    }

    private static void loadConfig() {
        try (BufferedReader reader = new BufferedReader(new FileReader("config.local.properties"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String value = line.trim();
                if (value.isEmpty() || value.startsWith("#")) continue;
                int split = value.indexOf('=');
                if (split < 1) continue;
                String key = value.substring(0, split).trim();
                String setting = value.substring(split + 1).trim();
                if (key.equals("UTIX_DB_URL")) dbUrl = setting;
                else if (key.equals("UTIX_DB_USER")) dbUser = setting;
                else if (key.equals("UTIX_DB_PASSWORD")) dbPassword = setting;
            }
        } catch (IOException e) {
        }
    }

    private static void checkSchema() throws SQLException {
        try (Statement check = db.createStatement(); ResultSet result = check.executeQuery("SELECT id FROM events LIMIT 0")) {
            if (result.getMetaData().getColumnCount() < 1) throw new SQLException("The UTix event schema is incomplete.");
        }
        try (Statement check = db.createStatement(); ResultSet result = check.executeQuery("SELECT password_salt,password_hash,password_iterations FROM students LIMIT 0")) {
            if (result.getMetaData().getColumnCount() != 3) throw new SQLException("The UTix student password schema is incomplete.");
        }
        try (Statement check = db.createStatement(); ResultSet result = check.executeQuery("SELECT password_salt,password_hash,password_iterations FROM organizers LIMIT 0")) {
            if (result.getMetaData().getColumnCount() != 3) throw new SQLException("The UTix organizer password schema is incomplete.");
        }
    }

    private static void showConnectionError(SQLException e) {
        if (e.getErrorCode() == 1045 || e.getErrorCode() == 1044) {
            ConsoleUI.error("MySQL rejected the configured account or its permissions. Check config.local.properties and the grants in README.md.");
        } else if (e.getErrorCode() == 1049 || e.getErrorCode() == 1146) {
            ConsoleUI.error("The UTix database or its tables are missing. Run database/utix_schema.sql in MySQL Workbench.");
        } else if (e.getErrorCode() == 1054) {
            ConsoleUI.error("Password columns are missing. Run database/utix_password_migration.sql for an existing database.");
        } else if ("08S01".equals(e.getSQLState()) || e.getErrorCode() == 2002 || e.getErrorCode() == 2003) {
            ConsoleUI.error("MySQL is not reachable at the configured host and port. Start the server and check UTIX_DB_URL in config.local.properties.");
        } else {
            ConsoleUI.error("UTix could not connect to MySQL. Check the server, schema, JDBC driver, and config.local.properties.");
        }
        if (e.getSQLState() != null) ConsoleUI.info("Connection diagnostic: SQLState " + e.getSQLState() + ", code " + e.getErrorCode() + ".");
    }
}
