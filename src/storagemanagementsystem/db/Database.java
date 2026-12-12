package storagemanagementsystem.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Holds the single shared JDBC connection for the app.
 * Settings come from db.properties in the folder the app runs from
 * (the project root when run from NetBeans/IntelliJ). See db.properties.example.
 */
public final class Database {

    private static final Path CONFIG_FILE = Path.of("db.properties");
    private static Connection connection;

    private Database() {
    }

    public static synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            Properties p = loadConfig();
            connection = DriverManager.getConnection(
                    p.getProperty("db.url", "jdbc:mysql://localhost:3306/storage_db?createDatabaseIfNotExist=true"),
                    p.getProperty("db.user", "root"),
                    p.getProperty("db.password", ""));
        }
        return connection;
    }

    public static synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // closing on exit, nothing useful to do
            }
            connection = null;
        }
    }

    private static Properties loadConfig() throws SQLException {
        Properties p = new Properties();
        if (Files.exists(CONFIG_FILE)) {
            try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
                p.load(in);
            } catch (IOException e) {
                throw new SQLException("Could not read " + CONFIG_FILE.toAbsolutePath(), e);
            }
        }
        return p;
    }
}
