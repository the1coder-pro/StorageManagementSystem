package storagemanagementsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import storagemanagementsystem.model.ActivityLog;

/** Activity logs: written by every stock/location action, shown in Tab 4. */
public class ActivityLogDAO {

    public static final String CHECK_IN = "CHECK_IN";
    public static final String CHECK_OUT = "CHECK_OUT";
    public static final String REASSIGN = "REASSIGN";
    public static final String THRESHOLD = "THRESHOLD";
    public static final String LOGIN = "LOGIN";
    public static final String LOGOUT = "LOGOUT";
    public static final String ADD_ITEM = "ADD_ITEM";
    public static final String EDIT_ITEM = "EDIT_ITEM";
    public static final String DELETE_ITEM = "DELETE_ITEM";
    public static final String ADD_LOCATION = "ADD_LOCATION";
    public static final String EDIT_LOCATION = "EDIT_LOCATION";
    public static final String DELETE_LOCATION = "DELETE_LOCATION";
    public static final String ADD_CATEGORY = "ADD_CATEGORY";
    public static final String EDIT_CATEGORY = "EDIT_CATEGORY";
    public static final String DELETE_CATEGORY = "DELETE_CATEGORY";
    public static final String CREATE_USER = "CREATE_USER";
    public static final String DELETE_USER = "DELETE_USER";
    public static final String APPROVE_USER = "APPROVE_USER";

    private final Connection connection;

    public ActivityLogDAO(Connection connection) {
        this.connection = connection;
    }

    public void log(String username, String actionType, String details) throws SQLException {
        String sql = "INSERT INTO activity_logs (username, action_type, details) VALUES (?, ?, ?)";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, username);
            st.setString(2, actionType);
            st.setString(3, details);
            st.executeUpdate();
        }
    }

    /** Newest first. */
    public List<ActivityLog> findRecent(int limit) throws SQLException {
        List<ActivityLog> list = new ArrayList<>();
        String sql = "SELECT log_id, username, action_type, details, timestamp FROM activity_logs "
                + "ORDER BY timestamp DESC, log_id DESC LIMIT ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setInt(1, limit);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("timestamp");
                    list.add(new ActivityLog(rs.getInt("log_id"), rs.getString("username"),
                            rs.getString("action_type"), rs.getString("details"),
                            ts == null ? null : ts.toLocalDateTime()));
                }
            }
        }
        return list;
    }
}
