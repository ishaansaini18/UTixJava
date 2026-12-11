package utix;

import static utix.Main.*;
import static utix.ConsoleUI.*;
import java.sql.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

class AccountService {
    private static final int PASSWORD_ITERATIONS = 600000;
    private static final int PASSWORD_SALT_BYTES = 16;
    private static final int PASSWORD_HASH_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    static void signup(String kind) throws SQLException, GeneralSecurityException {
        heading(kind.equals("STUDENT") ? "STUDENT SIGN UP" : "ORGANIZER SIGN UP");
        info("Use at least 8 characters. Password input is hidden and a salted password hash is stored.");
        String name = required("Full name");
        String email = universityEmail();
        String organization = "";
        if (kind.equals("ORGANIZER")) organization = required("Club or organization");
        char[] password = hiddenPassword("Create password");
        if (password == null) return;
        char[] confirmation = hiddenPassword("Confirm password");
        if (confirmation == null) { Arrays.fill(password, '\0'); return; }
        try {
            if (password.length < 8 || password.length > 128) { error("Password must be 8 to 128 characters long."); return; }
            if (!Arrays.equals(password, confirmation)) { error("Passwords do not match. Please try again."); return; }
            PasswordData credential = newPassword(password);
            String sql = kind.equals("STUDENT")
                    ? "INSERT INTO students(full_name,email,password_salt,password_hash,password_iterations) VALUES(?,?,?,?,?)"
                    : "INSERT INTO organizers(full_name,email,organization,password_salt,password_hash,password_iterations) VALUES(?,?,?,?,?,?)";
            try (PreparedStatement p = db.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                p.setString(1, name); p.setString(2, email);
                int next = 3;
                if (kind.equals("ORGANIZER")) p.setString(next++, organization);
                p.setString(next++, credential.salt); p.setString(next++, credential.hash); p.setInt(next, credential.iterations);
                p.executeUpdate();
                try (ResultSet r = p.getGeneratedKeys()) {
                    if (r.next()) {
                        accountId = r.getInt(1); accountName = name; accountEmail = email; role = kind;
                        currentAccount = createAccount(kind, accountId, accountName, accountEmail);
                    }
                }
                success("Account created. You are now signed in as " + accountName + ".");
            } catch (SQLException e) {
                if ("23000".equals(e.getSQLState())) error("An account already exists for that email. Sign in with its password."); else throw e;
            }
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
        }
    }
    static void signin(String kind) throws SQLException, GeneralSecurityException {
        heading(kind.equals("STUDENT") ? "STUDENT SIGN IN" : "ORGANIZER SIGN IN");
        String email = universityEmail();
        char[] password = hiddenPassword("Password");
        if (password == null) return;
        try {
            String table = kind.equals("STUDENT") ? "students" : "organizers";
            String sql = "SELECT id,full_name,email,password_salt,password_hash,password_iterations FROM " + table + " WHERE email=?";
            try (PreparedStatement p = db.prepareStatement(sql)) {
                p.setString(1, email);
                try (ResultSet r = p.executeQuery()) {
                    if (!r.next()) { error("Email or password is incorrect."); return; }
                    String saltText = r.getString("password_salt");
                    String hashText = r.getString("password_hash");
                    int iterations = r.getInt("password_iterations");
                    if (saltText == null || hashText == null) {
                        error("This account predates password sign-in. Ask the database owner about the password migration.");
                        return;
                    }
                    byte[] salt = fromHex(saltText);
                    byte[] expected = fromHex(hashText);
                    if (salt == null || expected == null || iterations < 100000 || iterations > 2000000) {
                        if (salt != null) Arrays.fill(salt, (byte) 0);
                        if (expected != null) Arrays.fill(expected, (byte) 0);
                        error("This account's password record is invalid. Ask the database owner for help."); return;
                    }
                    byte[] actual = derivePassword(password, salt, iterations);
                    boolean matches = MessageDigest.isEqual(expected, actual);
                    Arrays.fill(actual, (byte) 0); Arrays.fill(expected, (byte) 0); Arrays.fill(salt, (byte) 0);
                    if (!matches) { error("Email or password is incorrect."); return; }
                    accountId = r.getInt("id"); accountName = r.getString("full_name"); accountEmail = r.getString("email"); role = kind;
                    currentAccount = createAccount(kind, accountId, accountName, accountEmail);
                }
            }
            success("Signed in as " + accountName + ".");
        } finally { Arrays.fill(password, '\0'); }
    }
    static PasswordData newPassword(char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[PASSWORD_SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = derivePassword(password, salt, PASSWORD_ITERATIONS);
        PasswordData data = new PasswordData();
        data.salt = toHex(salt); data.hash = toHex(hash); data.iterations = PASSWORD_ITERATIONS;
        Arrays.fill(salt, (byte) 0); Arrays.fill(hash, (byte) 0);
        return data;
    }
    static byte[] derivePassword(char[] password, byte[] salt, int iterations) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, PASSWORD_HASH_BYTES * 8);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
    static String toHex(byte[] bytes) {
        char[] digits = "0123456789abcdef".toCharArray();
        char[] output = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 255;
            output[i * 2] = digits[value >>> 4]; output[i * 2 + 1] = digits[value & 15];
        }
        return new String(output);
    }
    static byte[] fromHex(String value) {
        if (value == null || value.length() % 2 != 0) return null;
        byte[] bytes = new byte[value.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            int high = Character.digit(value.charAt(i * 2), 16);
            int low = Character.digit(value.charAt(i * 2 + 1), 16);
            if (high < 0 || low < 0) return null;
            bytes[i] = (byte) ((high << 4) + low);
        }
        return bytes;
    }
    static String universityEmail() {
        while (true) {
            String email = ask("Chitkara email").toLowerCase();
            int at = email.indexOf('@');
            if (email.length() <= 254 && at > 0 && at == email.lastIndexOf('@') && email.endsWith("@chitkara.edu.in") && validLocalEmailPart(email.substring(0, at))) return email;
            error("Enter a valid address ending in @chitkara.edu.in.");
        }
    }
    static boolean validLocalEmailPart(String value) {
        if (value.length() == 0 || value.length() > 64 || value.charAt(0) == '.' || value.charAt(value.length() - 1) == '.') return false;
        boolean previousWasDot = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean letter = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
            if (!letter && c != '.' && c != '_' && c != '%' && c != '+' && c != '-') return false;
            if (c == '.' && previousWasDot) return false;
            previousWasDot = c == '.';
        }
        return true;
    }
    static AccountProfile createAccount(String accountRole, int id, String name, String email) {
        if ("STUDENT".equals(accountRole)) return new StudentAccount(id, name, email);
        return new OrganizerAccount(id, name, email);
    }
}
