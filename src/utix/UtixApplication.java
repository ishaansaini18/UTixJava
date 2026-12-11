package utix;

import static utix.Main.*;
import static utix.ConsoleUI.*;
import static utix.EventService.*;
import static utix.AccountService.*;
import static utix.OrganizerService.*;
import static utix.ContactService.*;
import java.sql.*;
import java.security.*;
import java.util.*;

class UtixApplication {
    static void run() {
        boolean running = true;
        boolean firstMenu = true;
        while (running) {
            if (!firstMenu) clearScreen();
            firstMenu = false;
            if (role.length() == 0) {
                menuOption("1", "Home and featured events");
                menuOption("2", "Browse / search events");
                menuOption("3", "Student sign up");
                menuOption("4", "Student sign in");
                menuOption("5", "Organizer sign up");
                menuOption("6", "Organizer sign in");
                menuOption("7", "About UTix");
                menuOption("8", "Contact / send enquiry");
                menuOption("0", "Exit");
            } else if ("STUDENT".equals(role)) {
                success("Signed in as " + currentAccount.roleTitle() + ": " + accountName + " (" + accountEmail + ")");
                menuOption("1", "Home and featured events");
                menuOption("2", "Browse / search events");
                menuOption("3", "My Tickets");
                menuOption("4", "About UTix");
                menuOption("5", "Contact / send enquiry");
                menuOption("9", "Log out");
                menuOption("0", "Exit");
            } else {
                success("Signed in as " + currentAccount.roleTitle() + ": " + accountName + " (" + accountEmail + ")");
                menuOption("1", "Home and featured events");
                menuOption("2", "Browse / search events");
                menuOption("3", "Organizer dashboard");
                menuOption("4", "Submit event proposal");
                menuOption("5", "About UTix");
                menuOption("6", "Contact / send enquiry");
                menuOption("9", "Log out");
                menuOption("0", "Exit");
            }
            String choice = ask("Choose an option");
            try {
                if ("0".equals(choice)) running = false;
                else if ("1".equals(choice)) home();
                else if ("2".equals(choice)) browse();
                else if (role.length() == 0 && "3".equals(choice)) signup("STUDENT");
                else if (role.length() == 0 && "4".equals(choice)) signin("STUDENT");
                else if (role.length() == 0 && "5".equals(choice)) signup("ORGANIZER");
                else if (role.length() == 0 && "6".equals(choice)) signin("ORGANIZER");
                else if (role.length() == 0 && "7".equals(choice)) about();
                else if (role.length() == 0 && "8".equals(choice)) contact();
                else if ("STUDENT".equals(role) && "3".equals(choice)) tickets();
                else if ("STUDENT".equals(role) && "4".equals(choice)) about();
                else if ("STUDENT".equals(role) && "5".equals(choice)) contact();
                else if ("ORGANIZER".equals(role) && "3".equals(choice)) dashboard();
                else if ("ORGANIZER".equals(role) && "4".equals(choice)) proposal();
                else if ("ORGANIZER".equals(role) && "5".equals(choice)) about();
                else if ("ORGANIZER".equals(role) && "6".equals(choice)) contact();
                else if (role.length() > 0 && "9".equals(choice)) logout();
                else error("That option is not available. Choose a number shown in the menu.");
            } catch (SQLException e) {
                error("That action could not be completed because of a database error. Your input was not logged.");
            } catch (GeneralSecurityException e) {
                error("Secure password processing failed. No account changes were made.");
            }
            if (running) pause();
        }
        success("Thank you for using UTix. Goodbye.");
    }
    static void home() throws SQLException {
        heading("WELCOME TO UTIX");
        System.out.println("  Discover. Book. Experience. - All with UTix.");
        System.out.println("  Find technical, cultural, sports, and workshop events in one place.");
        System.out.println("  Use Browse / search events to filter by words, category, and date.");
        ArrayList<Event> list = events("", "", "", 6, 0);
        showEvents(list);
        System.out.println("\n  Categories: Technical | Cultural | Sports | Workshops");
        System.out.println("  Next: browse events, open an event number for details, or sign in to book.");
    }
    static void browse() throws SQLException {
        heading("BROWSE EVENTS");
        String query = ask("Search title, description, or category (Enter for all)");
        String category = ask("Category: 1 Technical, 2 Cultural, 3 Sports, 4 Workshops, Enter all");
        if ("1".equals(category)) category = CATEGORIES[0];
        else if ("2".equals(category)) category = CATEGORIES[1];
        else if ("3".equals(category)) category = CATEGORIES[2];
        else if ("4".equals(category)) category = CATEGORIES[3];
        else if (category.length() > 0) { error("Unknown category; showing all categories."); category = ""; }
        String date = ask("Filter date DD-MM-YYYY (Enter for any date)");
        if (date.length() > 0) {
            if (!validDate(date)) { error("Enter a real date in DD-MM-YYYY format. Search cancelled."); return; }
            date = toDatabaseDate(date);
        }

        int page = 0;
        while (true) {
            ArrayList<Event> list = events(query, category, date, 10, page * 10);
            if (list.size() == 0) {
                if (page == 0) warning("No events match those filters. Try a different word, category, or date.");
                else warning("There are no more events in that direction.");
                return;
            }
            System.out.println("  Page " + (page + 1) + " (up to 10 events)");
            showEvents(list);
            String selected = ask("Event number for details, N next page, P previous page, M menu");
            if ("M".equalsIgnoreCase(selected)) return;
            if ("N".equalsIgnoreCase(selected)) { page++; continue; }
            if ("P".equalsIgnoreCase(selected)) { if (page > 0) page--; else warning("You are already on the first page."); continue; }
            int index = number(selected);
            if (index < 1 || index > list.size()) { error("Choose a number from this page, N, P, or M."); continue; }
            eventDetails(list.get(index - 1));
            return;
        }
    }
}
