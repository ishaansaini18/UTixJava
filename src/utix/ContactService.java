package utix;

import static utix.Main.*;
import static utix.ConsoleUI.*;
import static utix.AccountService.*;
import java.sql.*;

class ContactService {
    static void contact() throws SQLException {
        heading("CONTACT UTIX SUPPORT");
        info("Support: support@utix.in | +91 98765 43210");
        info("Chitkara University, Punjab | Monday-Saturday, 9 AM-6 PM");
        String name = required("Full name"); String email = universityEmail();
        String phone = ask("Phone (optional)"); String type = required("Enquiry type");
        String subject = required("Subject"); String message = required("Message");
        String sql = "INSERT INTO contact_messages(name,email,phone,enquiry_type,subject,message) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement p = db.prepareStatement(sql)) {
            p.setString(1, name); p.setString(2, email); p.setString(3, phone.length() == 0 ? null : phone);
            p.setString(4, type); p.setString(5, subject); p.setString(6, message); p.executeUpdate();
        }
        success("Your enquiry was saved. UTix support can follow up using your Chitkara email.");
    }
    static void about() {
        heading("ABOUT UTIX");
        System.out.println("UTix is a campus event discovery and ticket-booking platform for the Chitkara University community.");
        System.out.println("It brings Technical, Cultural, Sports, and Workshops events into one place.");
        System.out.println("Students can browse and track tickets; organizers can propose events for immediate approval.");
        System.out.println("Discover. Book. Experience. - All with UTix.");
        System.out.println("Support: support@utix.in | +91 98765 43210 | Chitkara University, Punjab");
    }
}
