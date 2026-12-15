package storagemanagementsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import storagemanagementsystem.model.Category;

/** Categories: Tab 1 filter combo box and Tab 3 management. */
public class CategoryDAO {

    private final Connection connection;

    public CategoryDAO(Connection connection) {
        this.connection = connection;
    }

    public List<Category> findAll() throws SQLException {
        List<Category> list = new ArrayList<>();
        String sql = "SELECT category_id, category_name FROM categories ORDER BY category_name";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(rs.getInt("category_id"), rs.getString("category_name")));
            }
        }
        return list;
    }

    /** Category -> number of items in it (the "Item Categories / Count" table in Tab 3). */
    public Map<Category, Integer> itemCounts() throws SQLException {
        Map<Category, Integer> counts = new LinkedHashMap<>();
        String sql = "SELECT c.category_id, c.category_name, COUNT(i.item_id) AS cnt FROM categories c "
                + "LEFT JOIN items i ON i.category_id = c.category_id "
                + "GROUP BY c.category_id, c.category_name ORDER BY c.category_name";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                counts.put(new Category(rs.getInt("category_id"), rs.getString("category_name")), rs.getInt("cnt"));
            }
        }
        return counts;
    }

    /** @return the new category id. */
    public int add(String name) throws SQLException {
        String sql = "INSERT INTO categories (category_name) VALUES (?)";
        try (PreparedStatement st = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            st.setString(1, name);
            st.executeUpdate();
            return UserDAO.generatedId(st);
        }
    }

    /** Fails with SQLException if another category already has this name. @return false if it no longer exists. */
    public boolean update(int categoryId, String name) throws SQLException {
        String sql = "UPDATE categories SET category_name = ? WHERE category_id = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, name);
            st.setInt(2, categoryId);
            return st.executeUpdate() == 1;
        }
    }

    /** Fails with SQLException if items still use this category. */
    public boolean delete(int categoryId) throws SQLException {
        try (PreparedStatement st = connection.prepareStatement("DELETE FROM categories WHERE category_id = ?")) {
            st.setInt(1, categoryId);
            return st.executeUpdate() == 1;
        }
    }
}
