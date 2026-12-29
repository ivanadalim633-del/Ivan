import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

class Item {
    public int id;
    public String name, brand, color, category, location, type, status, description, reporter, imagePath;
    public LocalDate date;
    public LocalDateTime createdAt;

    public Item(String name, String brand, String color, String category, String location, LocalDate date,
                String type, String status, String description, String reporter, String imagePath) {
        this.name = name;
        this.brand = brand;
        this.color = color;
        this.category = category;
        this.location = location;
        this.date = date;
        this.type = type;
        this.status = status;
        this.description = description;
        this.reporter = reporter;
        this.imagePath = imagePath;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    public String text() {
        return (id + " " + safe(name) + " " + safe(brand) + " " + safe(color) + " " + safe(category) + " "
                + safe(location) + " " + safe(type) + " " + safe(status) + " " + safe(reporter) + " "
                + safe(description)).toLowerCase();
    }
}

class Account {
    public final int id;
    public final String fullName, username, email, role, status;
    public final LocalDate created;
    public final LocalDateTime createdAt;

    public Account(int id, String fullName, String username, String email, String role, String status, LocalDateTime createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.email = email;
        this.role = role;
        this.status = (status == null || status.isEmpty()) ? "Active" : status;
        this.createdAt = createdAt;
        this.created = createdAt == null ? null : createdAt.toLocalDate();
    }
}

class NotificationItem {
    public final int id;
    public final String username, message;
    public final boolean isRead;
    public final LocalDateTime createdAt;

    public NotificationItem(int id, String username, String message, boolean isRead, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.message = message;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }
}

/** Connects directly to your existing XAMPP phpMyAdmin database (findback_db). */
public class DB {
    static final String DB_NAME = "findback_db";
    static final String URL = "jdbc:mysql://localhost:3306/" + DB_NAME
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&useUnicode=true&characterEncoding=UTF-8";
    static final String USER = "root";
    static final String PASS = "";

    public static String error;

    private static Connection connect() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found. Add mysql-connector-j JAR to Libraries.", "08001", e);
        }
        return DriverManager.getConnection(URL, USER, PASS);
    }

    private static void fail(SQLException e) {
        e.printStackTrace();
        if (e.getErrorCode() == 1049) {
            error = "Database '" + DB_NAME + "' was not found in phpMyAdmin.";
        } else if (e.getErrorCode() == 1045) {
            error = "Access denied for MySQL user '" + USER + "'. Check USER/PASS in DB.java.";
        } else if (e.getSQLState() != null && e.getSQLState().startsWith("08")) {
            error = "Cannot connect to XAMPP MySQL (localhost:3306).\n"
                    + "Make sure MySQL is started in XAMPP Control Panel and mysql-connector-j is in Libraries.\n("
                    + e.getMessage() + ")";
        } else {
            error = e.getMessage();
        }
    }

    public static boolean isOnline() {
        try (Connection c = connect(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT 1")) {
            return rs.next();
        } catch (SQLException e) {
            return false;
        }
    }

    /** Connects to your existing findback_db and seeds starter accounts only if the users table is empty. */
    public static boolean setup() {
        error = null;
        try (Connection c = connect(); Statement st = c.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
                rs.next();
                if (rs.getInt(1) == 0) {
                    addUser(c, "Administrator", "admin", "admin@findback.com", "admin123", "admin", "Active");
                    addUser(c, "Juan Dela Cruz", "user", "juandelacruz@gmail.com", "user123", "user", "Active");
                }
            }
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    private static boolean hasTable(Connection c, String table) {
        try {
            DatabaseMetaData meta = c.getMetaData();
            try (ResultSet rs = meta.getTables(DB_NAME, null, table, new String[]{"TABLE"})) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    private static boolean hasColumn(Connection c, String table, String column) {
        try {
            DatabaseMetaData meta = c.getMetaData();
            try (ResultSet rs = meta.getColumns(DB_NAME, null, table, column)) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ password hashing

    private static byte[] pbkdf2(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 65536, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String hash(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(pbkdf2(password, salt));
    }

    public static boolean verify(String password, String stored) {
        if (stored == null) return false;
        if (!stored.contains(":")) return password.equals(stored);
        String[] parts = stored.split(":");
        if (parts.length != 2) return false;
        byte[] salt = Base64.getDecoder().decode(parts[0]);
        byte[] expected = Base64.getDecoder().decode(parts[1]);
        return MessageDigest.isEqual(expected, pbkdf2(password, salt));
    }

    // ------------------------------------------------------------------ accounts

    private static void addUser(Connection c, String full, String username, String email, String password,
                                String role, String status) throws SQLException {
        if (hasColumn(c, "users", "status")) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO users (full_name, username, email, password_hash, role, status) VALUES (?,?,?,?,?,?)")) {
                ps.setString(1, full);
                ps.setString(2, username);
                ps.setString(3, email);
                ps.setString(4, hash(password));
                ps.setString(5, role);
                ps.setString(6, status);
                ps.executeUpdate();
            }
        } else {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO users (full_name, username, email, password_hash, role) VALUES (?,?,?,?,?)")) {
                ps.setString(1, full);
                ps.setString(2, username);
                ps.setString(3, email);
                ps.setString(4, hash(password));
                ps.setString(5, role);
                ps.executeUpdate();
            }
        }
    }

    private static boolean exists(Connection c, String column, String value) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE " + column + " = ?")) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Account account(ResultSet rs) throws SQLException {
        Timestamp t = rs.getTimestamp("created_at");
        String st = "Active";
        try {
            String val = rs.getString("status");
            if (val != null && !val.isEmpty()) st = val;
        } catch (SQLException ignored) { }
        return new Account(rs.getInt("id"), rs.getString("full_name"), rs.getString("username"),
                rs.getString("email"), rs.getString("role"), st, t == null ? null : t.toLocalDateTime());
    }

    public static Account login(String username, String password) {
        error = null;
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && verify(password, rs.getString("password_hash"))) {
                    return account(rs);
                }
            }
        } catch (SQLException e) {
            fail(e);
        }
        return null;
    }

    public static Account getAccount(String username) {
        error = null;
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return account(rs);
            }
        } catch (SQLException e) {
            fail(e);
        }
        return null;
    }

    public static String register(String full, String username, String email, String password) {
        return createUserByAdmin(full, username, email, password, "user", "Active");
    }

    public static String createUserByAdmin(String full, String username, String email, String password,
                                           String role, String status) {
        error = null;
        try (Connection c = connect()) {
            if (exists(c, "username", username)) return "That username is already taken.";
            if (exists(c, "email", email)) return "That email is already registered.";
            addUser(c, full, username, email, password, role, status);
            return null;
        } catch (SQLException e) {
            fail(e);
            return "Could not create the account.";
        }
    }

    public static String updateUserByAdmin(int id, String fullName, String email, String role, String status) {
        error = null;
        try (Connection c = connect()) {
            try (PreparedStatement chk = c.prepareStatement("SELECT 1 FROM users WHERE email = ? AND id <> ?")) {
                chk.setString(1, email);
                chk.setInt(2, id);
                try (ResultSet rs = chk.executeQuery()) {
                    if (rs.next()) return "That email is already used by another account.";
                }
            }
            if (hasColumn(c, "users", "status")) {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE users SET full_name = ?, email = ?, role = ?, status = ? WHERE id = ?")) {
                    ps.setString(1, fullName);
                    ps.setString(2, email);
                    ps.setString(3, role);
                    ps.setString(4, status);
                    ps.setInt(5, id);
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE users SET full_name = ?, email = ?, role = ? WHERE id = ?")) {
                    ps.setString(1, fullName);
                    ps.setString(2, email);
                    ps.setString(3, role);
                    ps.setInt(4, id);
                    ps.executeUpdate();
                }
            }
            return null;
        } catch (SQLException e) {
            fail(e);
            return "Could not update user.";
        }
    }

    public static boolean deleteUserByAdmin(int id) {
        error = null;
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    public static String changePassword(String username, String current, String newPassword) {
        error = null;
        try (Connection c = connect()) {
            String stored = null;
            try (PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM users WHERE username = ?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) stored = rs.getString(1);
                }
            }
            if (stored == null) return "Account not found.";
            if (!verify(current, stored)) return "Current password is incorrect.";
            try (PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash = ? WHERE username = ?")) {
                ps.setString(1, hash(newPassword));
                ps.setString(2, username);
                ps.executeUpdate();
            }
            return null;
        } catch (SQLException e) {
            fail(e);
            return "Could not update the password (database error).";
        }
    }

    public static String updateProfile(String username, String fullName, String email) {
        error = null;
        try (Connection c = connect()) {
            try (PreparedStatement chk = c.prepareStatement("SELECT 1 FROM users WHERE email = ? AND username <> ?")) {
                chk.setString(1, email);
                chk.setString(2, username);
                try (ResultSet rs = chk.executeQuery()) {
                    if (rs.next()) return "That email is already used by another account.";
                }
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE users SET full_name = ?, email = ? WHERE username = ?")) {
                ps.setString(1, fullName);
                ps.setString(2, email);
                ps.setString(3, username);
                ps.executeUpdate();
            }
            return null;
        } catch (SQLException e) {
            fail(e);
            return "Could not update profile.";
        }
    }

    public static String resetPasswordByAdmin(int id, String newPassword) {
        error = null;
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
            ps.setString(1, hash(newPassword));
            ps.setInt(2, id);
            ps.executeUpdate();
            return null;
        } catch (SQLException e) {
            fail(e);
            return "Could not reset password.";
        }
    }

    public static String resetPasswordByEmail(String username, String email, String newPassword) {
        error = null;
        try (Connection c = connect()) {
            Integer userId = null;
            try (PreparedStatement q = c.prepareStatement(
                    "SELECT id FROM users WHERE username = ? AND LOWER(email) = LOWER(?)")) {
                q.setString(1, username);
                q.setString(2, email);
                try (ResultSet rs = q.executeQuery()) {
                    if (rs.next()) userId = rs.getInt(1);
                }
            }
            if (userId == null) return "Username and email address do not match our records.";
            try (PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
                ps.setString(1, hash(newPassword));
                ps.setInt(2, userId);
                ps.executeUpdate();
            }
            return null;
        } catch (SQLException e) {
            fail(e);
            return "Could not reset password (database error).";
        }
    }

    public static List<Account> loadAllUsers() {
        error = null;
        List<Account> out = new ArrayList<>();
        try (Connection c = connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM users ORDER BY created_at DESC, id DESC")) {
            while (rs.next()) out.add(account(rs));
            return out;
        } catch (SQLException e) {
            fail(e);
            return null;
        }
    }

    // ------------------------------------------------------------------ items

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    public static List<Item> loadItems() {
        error = null;
        List<Item> out = new ArrayList<>();
        try (Connection c = connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM items ORDER BY item_date DESC, id DESC")) {
            while (rs.next()) {
                java.sql.Date sqlDate = rs.getDate("item_date");
                LocalDate itemDate = sqlDate == null ? LocalDate.now() : sqlDate.toLocalDate();
                Item i = new Item(nz(rs.getString("name")), nz(rs.getString("brand")), nz(rs.getString("color")),
                        nz(rs.getString("category")), nz(rs.getString("location")), itemDate,
                        nz(rs.getString("type")), nz(rs.getString("status")), nz(rs.getString("description")),
                        nz(rs.getString("reporter")), nz(rs.getString("image_path")));
                i.id = rs.getInt("id");
                Timestamp t = rs.getTimestamp("created_at");
                i.createdAt = t == null ? null : t.toLocalDateTime();
                out.add(i);
            }
            return out;
        } catch (SQLException e) {
            fail(e);
            return null;
        }
    }

    public static boolean insertItem(Item i) {
        error = null;
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO items (name, brand, color, category, location, item_date, type, status, "
                        + "description, reporter, image_path) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nz(i.name));
            ps.setString(2, nz(i.brand));
            ps.setString(3, nz(i.color));
            ps.setString(4, nz(i.category));
            ps.setString(5, nz(i.location));
            ps.setDate(6, java.sql.Date.valueOf(i.date == null ? LocalDate.now() : i.date));
            ps.setString(7, nz(i.type));
            ps.setString(8, nz(i.status));
            ps.setString(9, nz(i.description));
            ps.setString(10, nz(i.reporter));
            ps.setString(11, nz(i.imagePath));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) i.id = keys.getInt(1);
            }
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    public static boolean updateItem(Item i) {
        error = null;
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(
                "UPDATE items SET name=?, brand=?, color=?, category=?, location=?, item_date=?, "
                        + "type=?, description=?, image_path=? WHERE id=?")) {
            ps.setString(1, nz(i.name));
            ps.setString(2, nz(i.brand));
            ps.setString(3, nz(i.color));
            ps.setString(4, nz(i.category));
            ps.setString(5, nz(i.location));
            ps.setDate(6, java.sql.Date.valueOf(i.date == null ? LocalDate.now() : i.date));
            ps.setString(7, nz(i.type));
            ps.setString(8, nz(i.description));
            ps.setString(9, nz(i.imagePath));
            ps.setInt(10, i.id);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    public static boolean setStatus(int id, String status) {
        error = null;
        try (Connection c = connect()) {
            String itemName = null, reporter = null;
            try (PreparedStatement q = c.prepareStatement("SELECT name, reporter FROM items WHERE id = ?")) {
                q.setInt(1, id);
                try (ResultSet rs = q.executeQuery()) {
                    if (rs.next()) {
                        itemName = rs.getString("name");
                        reporter = rs.getString("reporter");
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE items SET status = ? WHERE id = ?")) {
                ps.setString(1, status);
                ps.setInt(2, id);
                ps.executeUpdate();
            }
            if (reporter != null && itemName != null && hasTable(c, "notifications")) {
                insertNotification(c, reporter, "Your report \"" + itemName + "\" (#" + id + ") is now marked as " + status + ".");
            }
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    public static boolean deleteItem(int id) {
        error = null;
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM items WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    // ------------------------------------------------------------------ notifications (safe if table not created yet)

    private static void insertNotification(Connection c, String username, String message) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO notifications (username, message) VALUES (?, ?)")) {
            ps.setString(1, username);
            ps.setString(2, message);
            ps.executeUpdate();
        }
    }

    public static void addNotification(String username, String message) {
        try (Connection c = connect()) {
            if (!hasTable(c, "notifications")) return;
            insertNotification(c, username, message);
        } catch (SQLException ignored) { }
    }

    public static int unreadCount(String username) {
        try (Connection c = connect()) {
            if (!hasTable(c, "notifications")) return 0;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM notifications WHERE username = ? AND is_read = 0")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        } catch (SQLException e) {
            return 0;
        }
    }

    public static List<NotificationItem> loadNotifications(String username) {
        List<NotificationItem> list = new ArrayList<>();
        try (Connection c = connect()) {
            if (!hasTable(c, "notifications")) return list;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT * FROM notifications WHERE username = ? ORDER BY created_at DESC, id DESC LIMIT 30")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Timestamp t = rs.getTimestamp("created_at");
                        list.add(new NotificationItem(rs.getInt("id"), rs.getString("username"),
                                rs.getString("message"), rs.getInt("is_read") == 1,
                                t == null ? null : t.toLocalDateTime()));
                    }
                }
            }
        } catch (SQLException ignored) { }
        return list;
    }

    public static void markAllRead(String username) {
        try (Connection c = connect()) {
            if (!hasTable(c, "notifications")) return;
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE notifications SET is_read = 1 WHERE username = ?")) {
                ps.setString(1, username);
                ps.executeUpdate();
            }
        } catch (SQLException ignored) { }
    }
}
