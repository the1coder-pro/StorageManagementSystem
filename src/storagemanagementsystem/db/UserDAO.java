package storagemanagementsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import storagemanagementsystem.model.Role;
import storagemanagementsystem.model.User;

/** Login (W1) and user management (Tab 4). */
public class UserDAO {

    private final Connection connection;

    public UserDAO(Connection connection) {
        this.connection = connection;
    }

    /** @return the user if username and password match, otherwise null. */
    public User authenticate(String username, char[] password) throws SQLException {
        String sql = "SELECT user_id, username, password_hash, role, status FROM users WHERE username = ? AND status = 'ACTIVE'";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, username);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next() && PasswordUtil.verify(password, rs.getString("password_hash"))) {
                    return map(rs);
                }
            }
        }
        return null;
    }

    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT user_id, username, role, status FROM users ORDER BY username";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                users.add(map(rs));
            }
        }
        return users;
    }

    /** Creates a user; the password is hashed before saving. @return the new user id. */
    public int create(String username, char[] password, Role role) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?)";
        try (PreparedStatement st = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            st.setString(1, username);
            st.setString(2, PasswordUtil.hash(password));
            st.setString(3, role.name());
            st.executeUpdate();
            return generatedId(st);
        }
    }

    public boolean changePassword(int userId, char[] newPassword) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, PasswordUtil.hash(newPassword));
            st.setInt(2, userId);
            return st.executeUpdate() == 1;
        }
    }

    public boolean delete(int userId) throws SQLException {
        try (PreparedStatement st = connection.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            st.setInt(1, userId);
            return st.executeUpdate() == 1;
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("user_id"), rs.getString("username"),
                Role.valueOf(rs.getString("role")), rs.getString("status"));
    }

    static int generatedId(PreparedStatement st) throws SQLException {
        try (ResultSet keys = st.getGeneratedKeys()) {
            return keys.next() ? keys.getInt(1) : -1;
        }
    }
    public boolean isPending(String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE username = ? AND status = 'PENDING'";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, username);
            try (ResultSet rs = st.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int registerPending(String username, char[] password, Role role) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, role, status) VALUES (?, ?, ?, 'PENDING')";
        try (PreparedStatement st = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            st.setString(1, username);
            st.setString(2, PasswordUtil.hash(password));
            st.setString(3, role.name());
            st.executeUpdate();
            return generatedId(st);
        }
    }

    public List<User> findPendingUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT user_id, username, role, status FROM users WHERE status = 'PENDING' ORDER BY username";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                users.add(map(rs));
            }
        }
        return users;
    }

    public boolean approveUser(int userId) throws SQLException {
        String sql = "UPDATE users SET status = 'ACTIVE' WHERE user_id = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setInt(1, userId);
            return st.executeUpdate() == 1;
        }
    }

    /** Number of ACTIVE admins; used so the last admin account can't be deleted. */
    public int countActiveAdmins() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND status = 'ACTIVE'";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
