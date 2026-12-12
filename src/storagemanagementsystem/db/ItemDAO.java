package storagemanagementsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import storagemanagementsystem.model.Item;
import storagemanagementsystem.model.StockRules;

/**
 * Items: Tab 1 (table, search, check in/out), Tab 2 (barcode lookup, reassign)
 * and Tab 3 (min thresholds). Every change that must be logged runs in one
 * transaction with its activity_logs row, as in TDD section 4.1.
 */
public class ItemDAO {

    private static final String SELECT_ITEMS =
            "SELECT i.item_id, i.barcode, i.item_name, i.category_id, c.category_name, "
            + "i.location_id, l.location_code, i.quantity, i.min_threshold "
            + "FROM items i "
            + "JOIN categories c ON c.category_id = i.category_id "
            + "JOIN locations l ON l.location_id = i.location_id ";

    private final Connection connection;

    public ItemDAO(Connection connection) {
        this.connection = connection;
    }

    public List<Item> findAll() throws SQLException {
        return search(null, null);
    }

    /**
     * Tab 1 search bar.
     * @param text matches item name or barcode (null/blank = any)
     * @param categoryId category filter (null = all categories)
     */
    public List<Item> search(String text, Integer categoryId) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_ITEMS).append("WHERE 1=1 ");
        boolean hasText = text != null && !text.isBlank();
        if (hasText) {
            sql.append("AND (i.item_name LIKE ? OR i.barcode LIKE ?) ");
        }
        if (categoryId != null) {
            sql.append("AND i.category_id = ? ");
        }
        sql.append("ORDER BY i.item_id");

        try (PreparedStatement st = connection.prepareStatement(sql.toString())) {
            int idx = 1;
            if (hasText) {
                String like = "%" + escapeLike(text.trim()) + "%";
                st.setString(idx++, like);
                st.setString(idx++, like);
            }
            if (categoryId != null) {
                st.setInt(idx, categoryId);
            }
            return readItems(st);
        }
    }

    public List<Item> findLowStock() throws SQLException {
        try (PreparedStatement st = connection.prepareStatement(
                SELECT_ITEMS + "WHERE i.quantity < i.min_threshold ORDER BY i.item_id")) {
            return readItems(st);
        }
    }

    /** Tab 2 barcode lookup. @return the item or null if no item has this barcode. */
    public Item findByBarcode(String barcode) throws SQLException {
        try (PreparedStatement st = connection.prepareStatement(SELECT_ITEMS + "WHERE i.barcode = ?")) {
            st.setString(1, barcode);
            List<Item> found = readItems(st);
            return found.isEmpty() ? null : found.get(0);
        }
    }

    public Item findById(int itemId) throws SQLException {
        try (PreparedStatement st = connection.prepareStatement(SELECT_ITEMS + "WHERE i.item_id = ?")) {
            st.setInt(1, itemId);
            List<Item> found = readItems(st);
            return found.isEmpty() ? null : found.get(0);
        }
    }

    /** Admin: add a new item. @return the new item id. */
    public int add(String barcode, String name, int categoryId, int locationId,
                   int quantity, int minThreshold) throws SQLException {
        String sql = "INSERT INTO items (barcode, item_name, category_id, location_id, quantity, min_threshold) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement st = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            st.setString(1, barcode);
            st.setString(2, name);
            st.setInt(3, categoryId);
            st.setInt(4, locationId);
            st.setInt(5, quantity);
            st.setInt(6, minThreshold);
            st.executeUpdate();
            return UserDAO.generatedId(st);
        }
    }

    /** Admin: edit an item's details (not quantity: use checkIn/checkOut for that). */
    public boolean update(int itemId, String barcode, String name, int categoryId, int minThreshold)
            throws SQLException {
        String sql = "UPDATE items SET barcode = ?, item_name = ?, category_id = ?, min_threshold = ? "
                + "WHERE item_id = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, barcode);
            st.setString(2, name);
            st.setInt(3, categoryId);
            st.setInt(4, minThreshold);
            st.setInt(5, itemId);
            return st.executeUpdate() == 1;
        }
    }

    /** Admin: delete an item. */
    public boolean delete(int itemId) throws SQLException {
        try (PreparedStatement st = connection.prepareStatement("DELETE FROM items WHERE item_id = ?")) {
            st.setInt(1, itemId);
            return st.executeUpdate() == 1;
        }
    }

    /** D1 dialog "Check In": adds stock and logs CHECK_IN. */
    public boolean checkIn(int itemId, int amount, String username) throws SQLException {
        requirePositive(amount);
        return updateStock(itemId, amount, username, ActivityLogDAO.CHECK_IN);
    }

    /** D1 dialog "Check Out": removes stock and logs CHECK_OUT. @return false if not enough stock. */
    public boolean checkOut(int itemId, int amount, String username) throws SQLException {
        requirePositive(amount);
        return updateStock(itemId, -amount, username, ActivityLogDAO.CHECK_OUT);
    }

    /**
     * Changes quantity by quantityChange and writes a log row, in one transaction (TDD 4.1).
     * The WHERE clause refuses to let quantity go below 0.
     * @return false if the item does not exist or there is not enough stock.
     */
    public boolean updateStock(int itemId, int quantityChange, String username, String actionType)
            throws SQLException {
        String updateSql = "UPDATE items SET quantity = quantity + ? WHERE item_id = ? AND (quantity + ?) >= 0";
        return inTransaction(() -> {
            try (PreparedStatement st = connection.prepareStatement(updateSql)) {
                st.setInt(1, quantityChange);
                st.setInt(2, itemId);
                st.setInt(3, quantityChange);
                if (st.executeUpdate() == 0) {
                    return false; // not enough stock, or no such item
                }
            }
            new ActivityLogDAO(connection).log(username, actionType,
                    "Updated item " + itemId + " by " + quantityChange + " units.");
            return true;
        });
    }

    /** Tab 2 "Update Location": moves the item and logs REASSIGN. */
    public boolean reassignLocation(int itemId, int newLocationId, String username) throws SQLException {
        return inTransaction(() -> {
            try (PreparedStatement st = connection.prepareStatement(
                    "UPDATE items SET location_id = ? WHERE item_id = ?")) {
                st.setInt(1, newLocationId);
                st.setInt(2, itemId);
                if (st.executeUpdate() == 0) {
                    return false;
                }
            }
            new ActivityLogDAO(connection).log(username, ActivityLogDAO.REASSIGN,
                    "Moved item " + itemId + " to location " + newLocationId + ".");
            return true;
        });
    }

    /** Tab 3 "Save Threshold": sets the min stock warning value and logs it. */
    public boolean updateMinThreshold(int itemId, int minThreshold, String username) throws SQLException {
        if (!StockRules.isValidThreshold(minThreshold)) {
            throw new IllegalArgumentException("Threshold cannot be negative");
        }
        return inTransaction(() -> {
            try (PreparedStatement st = connection.prepareStatement(
                    "UPDATE items SET min_threshold = ? WHERE item_id = ?")) {
                st.setInt(1, minThreshold);
                st.setInt(2, itemId);
                if (st.executeUpdate() == 0) {
                    return false;
                }
            }
            new ActivityLogDAO(connection).log(username, ActivityLogDAO.THRESHOLD,
                    "Set min threshold of item " + itemId + " to " + minThreshold + ".");
            return true;
        });
    }

    // ------------------------------------------------------------------

    @FunctionalInterface
    private interface SqlWork {
        boolean run() throws SQLException;
    }

    /** Runs work in a transaction: commit if it returns true, roll back if false or on error. */
    private boolean inTransaction(SqlWork work) throws SQLException {
        boolean oldAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            boolean ok = work.run();
            if (ok) {
                connection.commit();
            } else {
                connection.rollback();
            }
            return ok;
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(oldAutoCommit);
        }
    }

    private List<Item> readItems(PreparedStatement st) throws SQLException {
        List<Item> items = new ArrayList<>();
        try (ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                items.add(new Item(
                        rs.getInt("item_id"),
                        rs.getString("barcode"),
                        rs.getString("item_name"),
                        rs.getInt("category_id"),
                        rs.getString("category_name"),
                        rs.getInt("location_id"),
                        rs.getString("location_code"),
                        rs.getInt("quantity"),
                        rs.getInt("min_threshold")));
            }
        }
        return items;
    }

    private static void requirePositive(int amount) {
        if (!StockRules.isValidAmount(amount)) {
            throw new IllegalArgumentException("Amount must be greater than 0");
        }
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
