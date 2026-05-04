package database;

import model.Message;
import model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages all JDBC / MySQL operations for the ChatApp.
 * Design pattern : Singleton
 *
 * IMPORTANT: Change DB_USER and DB_PASS to match your MySQL setup.
 */
public class DatabaseManager {

    private static final String DB_URL  = "jdbc:mysql://localhost:3306/chatapp?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";   // <-- Change this
    private static final String DB_PASS = "Admin123";   // <-- Change this

    private static DatabaseManager instance;
    private Connection connection;

    private DatabaseManager() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC Driver not found! Add mysql-connector-j.jar to lib/ folder.", e);
        }
        connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        System.out.println("[DB] Connected to MySQL successfully.");
    }

    public static synchronized DatabaseManager getInstance() throws SQLException {
        if (instance == null || instance.connection.isClosed()) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    // ── USER OPERATIONS ───────────────────────────────────────────────────

    public boolean registerUser(String username, String password) {
        String sql = "INSERT INTO users (username, password) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, password);
            ps.executeUpdate();
            System.out.println("[DB] Registered user: " + username);
            return true;
        } catch (SQLIntegrityConstraintViolationException e) {
            System.err.println("[DB] Username already exists: " + username);
            return false;
        } catch (SQLException e) {
            System.err.println("[DB] registerUser error: " + e.getMessage());
            return false;
        }
    }

    public User loginUser(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("password"),
                        rs.getTimestamp("created_at")
                    );
                }
            }
        } catch (SQLException e) {
            System.err.println("[DB] loginUser error: " + e.getMessage());
        }
        return null;
    }

    public List<String> getAllUsers() {
        List<String> users = new ArrayList<>();
        String sql = "SELECT username FROM users ORDER BY username ASC";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(rs.getString("username"));
            }
        } catch (SQLException e) {
            System.err.println("[DB] getAllUsers error: " + e.getMessage());
        }
        return users;
    }

    // ── MESSAGE OPERATIONS ────────────────────────────────────────────────

    public void saveMessage(String sender, String receiver, String content) {
        String sql = "INSERT INTO messages (sender, receiver, message) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, sender);
            ps.setString(2, receiver);
            ps.setString(3, content);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DB] saveMessage error: " + e.getMessage());
        }
    }

    public List<Message> getChatHistory(String user1, String user2) {
        List<Message> history = new ArrayList<>();
        String sql = "SELECT * FROM messages " +
                     "WHERE (sender = ? AND receiver = ?) " +
                     "   OR (sender = ? AND receiver = ?) " +
                     "ORDER BY sent_at ASC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, user1); ps.setString(2, user2);
            ps.setString(3, user2); ps.setString(4, user1);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.add(new Message(
                        rs.getInt("id"),
                        rs.getString("sender"),
                        rs.getString("receiver"),
                        rs.getString("message"),
                        rs.getTimestamp("sent_at")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("[DB] getChatHistory error: " + e.getMessage());
        }
        return history;
    }
}
