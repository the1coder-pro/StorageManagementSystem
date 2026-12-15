package storagemanagementsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import storagemanagementsystem.model.Location;

/** Locations (Aisle/Shelf/Bin): Tab 2 reassign combo box and Tab 3 management. */
public class LocationDAO {

    private final Connection connection;

    public LocationDAO(Connection connection) {
        this.connection = connection;
    }

    public List<Location> findAll() throws SQLException {
        List<Location> list = new ArrayList<>();
        String sql = "SELECT location_id, location_code, description FROM locations ORDER BY location_code";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                list.add(new Location(rs.getInt("location_id"), rs.getString("location_code"),
                        rs.getString("description")));
            }
        }
        return list;
    }

    /** Location -> number of items stored there (Tab 3 locations table). */
    public Map<Location, Integer> itemCounts() throws SQLException {
        Map<Location, Integer> counts = new LinkedHashMap<>();
        String sql = "SELECT l.location_id, l.location_code, l.description, COUNT(i.item_id) AS cnt "
                + "FROM locations l LEFT JOIN items i ON i.location_id = l.location_id "
                + "GROUP BY l.location_id, l.location_code, l.description ORDER BY l.location_code";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                counts.put(new Location(rs.getInt("location_id"), rs.getString("location_code"),
                        rs.getString("description")), rs.getInt("cnt"));
            }
        }
        return counts;
    }

    /** @return the new location id. */
    public int add(String code, String description) throws SQLException {
        String sql = "INSERT INTO locations (location_code, description) VALUES (?, ?)";
        try (PreparedStatement st = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            st.setString(1, code);
            st.setString(2, description);
            st.executeUpdate();
            return UserDAO.generatedId(st);
        }
    }

    /** Fails with SQLException if another location already has this code. @return false if it no longer exists. */
    public boolean update(int locationId, String code, String description) throws SQLException {
        String sql = "UPDATE locations SET location_code = ?, description = ? WHERE location_id = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, code);
            st.setString(2, description);
            st.setInt(3, locationId);
            return st.executeUpdate() == 1;
        }
    }

    /** Fails with SQLException if items are still stored here. */
    public boolean delete(int locationId) throws SQLException {
        try (PreparedStatement st = connection.prepareStatement("DELETE FROM locations WHERE location_id = ?")) {
            st.setInt(1, locationId);
            return st.executeUpdate() == 1;
        }
    }
}
