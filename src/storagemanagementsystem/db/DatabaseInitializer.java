package storagemanagementsystem.db;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    public static void init() throws SQLException {
        Connection conn = Database.getConnection();
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    user_id INT AUTO_INCREMENT PRIMARY KEY,
                    username VARCHAR(50) NOT NULL UNIQUE,
                    password_hash VARCHAR(255) NOT NULL,
                    role VARCHAR(20) NOT NULL,
                    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS categories (
                    category_id INT AUTO_INCREMENT PRIMARY KEY,
                    category_name VARCHAR(100) NOT NULL UNIQUE
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS locations (
                    location_id INT AUTO_INCREMENT PRIMARY KEY,
                    location_code VARCHAR(50) NOT NULL UNIQUE,
                    description VARCHAR(255)
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS items (
                    item_id INT AUTO_INCREMENT PRIMARY KEY,
                    barcode VARCHAR(100) NOT NULL UNIQUE,
                    item_name VARCHAR(150) NOT NULL,
                    category_id INT NOT NULL,
                    location_id INT NOT NULL,
                    quantity INT NOT NULL DEFAULT 0,
                    min_threshold INT NOT NULL DEFAULT 5,
                    FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE RESTRICT,
                    FOREIGN KEY (location_id) REFERENCES locations(location_id) ON DELETE RESTRICT
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS activity_logs (
                    log_id INT AUTO_INCREMENT PRIMARY KEY,
                    username VARCHAR(50) NOT NULL,
                    action_type VARCHAR(30) NOT NULL,
                    details TEXT,
                    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
            """);

            // A database made from an older database/schema.sql has no users.status column.
            if (!hasColumn(conn, "users", "status")) {
                stmt.execute("ALTER TABLE users ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'");
            }
        }
    }

    private static boolean hasColumn(Connection conn, String table, String column) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getColumns(conn.getCatalog(), null, table, column)) {
            return rs.next();
        }
    }

    public static boolean isFirstRun() throws SQLException {
        Connection conn = Database.getConnection();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
            return !rs.next() || rs.getInt(1) == 0;
        }
    }

    public static void resetDatabase() throws SQLException {
        Connection conn = Database.getConnection();
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("SET FOREIGN_KEY_CHECKS = 0");
            stmt.execute("DROP TABLE IF EXISTS activity_logs");
            stmt.execute("DROP TABLE IF EXISTS items");
            stmt.execute("DROP TABLE IF EXISTS locations");
            stmt.execute("DROP TABLE IF EXISTS categories");
            stmt.execute("DROP TABLE IF EXISTS users");
            stmt.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
        init();
    }
}