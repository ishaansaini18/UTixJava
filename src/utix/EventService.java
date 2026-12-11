package utix;

import static utix.Main.*;
import static utix.ConsoleUI.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.*;

class EventService {
    static ArrayList<Event> events(String query, String category, String date, int limit, int offset) throws SQLException {
        ArrayList<Event> list = new ArrayList<Event>();
        String sql = "SELECT id,event_code,title,category,event_date,event_time,venue,price,capacity,description FROM events WHERE is_published=1";
        try (PreparedStatement p = db.prepareStatement(sql)) {
            try (ResultSet r = p.executeQuery()) { while (r.next()) list.add(readEvent(r)); }
        }
        String normalizedQuery = query.toLowerCase();
        String selectedCategory = category;
        String selectedDate = date;
        try {
            return CompletableFuture.supplyAsync(() -> list.stream()
                    .filter(e -> normalizedQuery.length() == 0 || e.title.toLowerCase().contains(normalizedQuery)
                            || e.description.toLowerCase().contains(normalizedQuery)
                            || e.category.toLowerCase().contains(normalizedQuery))
                    .filter(e -> selectedCategory.length() == 0 || e.category.equalsIgnoreCase(selectedCategory))
                    .filter(e -> selectedDate.length() == 0 || e.date.equals(selectedDate))
                    .sorted(Comparator.comparing((Event e) -> e.date).thenComparing(e -> e.time))
                    .skip(offset).limit(limit)
                    .collect(Collectors.toCollection(ArrayList::new))).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Event search was interrupted.", e);
        } catch (ExecutionException e) {
            throw new SQLException("Event search could not be completed.", e.getCause());
        }
    }
    static Event readEvent(ResultSet r) throws SQLException {
        Event e = new Event();
        e.id = r.getInt("id"); e.code = r.getString("event_code"); e.title = r.getString("title");
        e.category = r.getString("category"); e.date = r.getString("event_date");
        e.time = r.getString("event_time"); e.venue = r.getString("venue"); e.price = r.getDouble("price");
        int cap = r.getInt("capacity"); e.capacity = r.wasNull() ? -1 : cap; e.description = r.getString("description");
        return e;
    }
    static void showEvents(ArrayList<Event> list) throws SQLException {
        if (list.size() == 0) { warning("No events are listed yet."); return; }
        System.out.println();
        info("  #  DATE        CATEGORY     PRICE       EVENT");
        System.out.println("  " + paint("--------------------------------------------------------------", DIM));
        for (int i = 0; i < list.size(); i++) {
            Event e = list.get(i);
            String priceText = e.price == 0.0 ? "Free" : String.format("INR %.2f", e.price);
            System.out.println("  " + paint(String.format("%2d  %-10s  %-11s  %-10s  %-36.36s", i + 1, displayDate(e.date), e.category, priceText, e.title), CYAN));
        }
    }
    static void eventDetails(Event e) throws SQLException {
        heading("EVENT DETAILS");
        System.out.println("  Title       : " + e.title);
        System.out.println("  Category    : " + e.category);
        System.out.println("  Description : " + e.description);
        System.out.println("  Date / time : " + displayDate(e.date) + " / " + e.time);
        System.out.println("  Venue       : " + e.venue);
        System.out.println("  Price       : " + (e.price == 0.0 ? "Free" : String.format("INR %.2f", e.price)));
        if (e.capacity < 0) info("  Availability: capacity was not supplied in the project data");
        else System.out.println("  Availability: " + Math.max(0, e.capacity - activeBookings(e.id)) + " of " + e.capacity + " remaining");
        if (currentAccount instanceof TicketBookingRole ticketRole && ticketRole.canBookTickets()) book(e);
        else warning("Sign in as a student to book this event.");
    }
    static int activeBookings(int eventId) throws SQLException {
        try (PreparedStatement p = db.prepareStatement("SELECT COUNT(*) FROM bookings WHERE event_id=? AND status='ACTIVE'")) {
            p.setInt(1, eventId); try (ResultSet r = p.executeQuery()) { r.next(); return r.getInt(1); }
        }
    }
    static void book(Event e) throws SQLException {
        String priceText = e.price == 0.0 ? "Free" : String.format("INR %.2f", e.price);
        if (!confirm("Book " + e.title + " for " + priceText + "?")) return;
        boolean oldAuto = db.getAutoCommit();
        try {
            db.setAutoCommit(false);
            try (PreparedStatement lock = db.prepareStatement("SELECT capacity FROM events WHERE id=? AND is_published=1 FOR UPDATE")) {
                lock.setInt(1, e.id);
                try (ResultSet r = lock.executeQuery()) {
                    if (!r.next()) { db.rollback(); error("This event is no longer available."); return; }
                    int capacity = r.getInt(1); boolean hasCapacity = !r.wasNull();
                    if (hasCapacity && activeBookings(e.id) >= capacity) { db.rollback(); error("This event has reached capacity."); return; }
                }
            }
            try (PreparedStatement p = db.prepareStatement("INSERT INTO bookings(student_id,event_id,ticket_ref,price_paid,status) VALUES(?,?,NULL,?,'ACTIVE')", Statement.RETURN_GENERATED_KEYS)) {
                p.setInt(1, accountId); p.setInt(2, e.id); p.setDouble(3, e.price); p.executeUpdate();
                try (ResultSet k = p.getGeneratedKeys()) {
                    if (!k.next()) throw new SQLException("Booking reference could not be created.");
                    int id = k.getInt(1);
                    try (PreparedStatement u = db.prepareStatement("UPDATE bookings SET ticket_ref=CONCAT('UTX',LPAD(?,8,'0')) WHERE id=?")) { u.setInt(1, id); u.setInt(2, id); u.executeUpdate(); }
                    db.commit(); success("Ticket booked. Reference: UTX" + String.format("%08d", id));
                }
            }
        } catch (SQLException e1) {
            db.rollback();
            if ("23000".equals(e1.getSQLState())) error("You already have an active ticket for this event.");
            else throw e1;
        } finally { db.setAutoCommit(oldAuto); }
    }
    static void tickets() throws SQLException {
        heading("MY TICKETS");
        String sql = "SELECT b.id,b.ticket_ref,b.price_paid,e.title,e.category,e.event_date,e.event_time,e.venue FROM bookings b JOIN events e ON e.id=b.event_id WHERE b.student_id=? AND b.status='ACTIVE' ORDER BY e.event_date";
        ArrayList<Integer> ids = new ArrayList<Integer>();
        try (PreparedStatement p = db.prepareStatement(sql)) {
            p.setInt(1, accountId); try (ResultSet r = p.executeQuery()) {
                int n = 0;
                while (r.next()) {
                    n++; ids.add(r.getInt("id"));
                    double paid = r.getDouble("price_paid");
                    String price = paid == 0.0 ? "Free" : String.format("INR %.2f", paid);
                    System.out.printf("%n%d. %s | %s | %s %s | %s | %s%n   Ticket reference: %s%n", n, r.getString("title"), r.getString("category"), displayDate(r.getString("event_date")), r.getString("event_time"), r.getString("venue"), price, r.getString("ticket_ref"));
                }
                if (n == 0) warning("No active tickets yet. Browse events to book your first one.");
            }
        }
        if (ids.size() == 0) return;
        String answer = ask("Enter a ticket number to cancel, or M for menu");
        if ("M".equalsIgnoreCase(answer)) return;
        int n = number(answer);
        if (n < 1 || n > ids.size()) { error("No ticket has that number."); return; }
        if (!confirm("Cancel this ticket? The cancellation will be saved.")) return;
        boolean oldAuto = db.getAutoCommit();
        try {
            db.setAutoCommit(false);
            int eventId;
            try (PreparedStatement p = db.prepareStatement("SELECT event_id FROM bookings WHERE id=? AND student_id=? AND status='ACTIVE' FOR UPDATE")) {
                p.setInt(1, ids.get(n - 1)); p.setInt(2, accountId);
                try (ResultSet r = p.executeQuery()) { if (!r.next()) { db.rollback(); error("Ticket is no longer active."); return; } eventId = r.getInt(1); }
            }
            try (PreparedStatement lock = db.prepareStatement("SELECT id FROM events WHERE id=? FOR UPDATE")) { lock.setInt(1, eventId); try (ResultSet r = lock.executeQuery()) { r.next(); } }
            try (PreparedStatement p = db.prepareStatement("UPDATE bookings SET status='CANCELLED',cancelled_at=CURRENT_TIMESTAMP WHERE id=? AND student_id=? AND status='ACTIVE'")) {
                p.setInt(1, ids.get(n - 1)); p.setInt(2, accountId); p.executeUpdate();
            }
            db.commit(); success("Ticket cancelled. Its capacity is available again if the event has a limit.");
        } catch (SQLException e) { db.rollback(); throw e; }
        finally { db.setAutoCommit(oldAuto); }
    }
}
