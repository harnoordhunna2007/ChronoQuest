/** 08-12-2026: JDBC connection factory using environment-based MySQL credentials. */
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Central JDBC connection factory for the MySQL database. */
public class Database {
    private static final String URL = System.getenv().getOrDefault(
        "CHRONOQUEST_DB_URL",
        "jdbc:mysql://localhost:3306/chronoquest_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    private static final String USER = System.getenv().getOrDefault("CHRONOQUEST_DB_USER", "root");
    private static final String PASS = System.getenv().getOrDefault("CHRONOQUEST_DB_PASSWORD", "");

    public boolean isConfigured() { return !PASS.isEmpty(); }

    public Connection connect() throws SQLException {
        if (PASS.isEmpty()) {
            throw new SQLException("Set CHRONOQUEST_DB_PASSWORD before using MySQL features.");
        }
        try {
            // Connector/J 8+ also supports automatic service loading; explicit loading is clear for JDBC teaching.
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL Connector/J driver is missing from the lib folder.", e);
        }
        return DriverManager.getConnection(URL, USER, PASS);
    }
}