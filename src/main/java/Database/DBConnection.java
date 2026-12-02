package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {
    private static final String URL =
            "jdbc:mysql://localhost:3306/fitness_tracker";

    private DBConnection() {
        // Utility class; do not instantiate.
    }

    public static Connection getConnection() throws SQLException {
        String user = System.getenv().getOrDefault("MYSQL_USER", "root");
        String password = System.getenv("MYSQL_PASSWORD");

        if (password == null || password.isBlank()) {
            throw new SQLException(
                    "MYSQL_PASSWORD is not set. Set it before starting the application.");
        }

        return DriverManager.getConnection(URL, user, password);
    }
}