package com.servicecloud.framework.utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

/**
 * Run this class ONCE as a Java Application to generate your test database.
 */
public class DatabaseSeederUtility {

    public static void main(String args[]) {
        // We will generate the qa_data.db file right in your resources folder
        String dbPath = System.getProperty("user.dir") + "/src/test/resources/qa_data.db";
        String url = "jdbc:sqlite:" + dbPath;

        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement()) {

            // 1. Create the Users Table using Modern Java Text Blocks (Java 15+)
            String createTableSQL = """
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL,
                        password TEXT NOT NULL,
                        role TEXT NOT NULL,
                        expected_success BOOLEAN NOT NULL
                    );
                    """;
            stmt.execute(createTableSQL);

            // 2. Clear old data (if any)
            stmt.execute("DELETE FROM users;");

            // 3. Insert Dummy Test Data
            String insert1 = "INSERT INTO users (username, password, role, expected_success) VALUES ('admin@qa.salesforce.com', 'SecurePass123!', 'Admin', 1);";
            String insert2 = "INSERT INTO users (username, password, role, expected_success) VALUES ('standard@qa.salesforce.com', 'StdPass123!', 'StandardUser', 1);";
            String insert3 = "INSERT INTO users (username, password, role, expected_success) VALUES ('invalid@qa.salesforce.com', 'WrongPass', 'None', 0);";

            stmt.execute(insert1);
            stmt.execute(insert2);
            stmt.execute(insert3);

            System.out.println("✅ Successfully generated SQLite database at: " + dbPath);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
