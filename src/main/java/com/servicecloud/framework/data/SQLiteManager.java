package com.servicecloud.framework.data;

import com.servicecloud.framework.config.ConfigReader;
import com.servicecloud.framework.reporting.Log;
import org.sqlite.SQLiteConfig;
import org.testng.annotations.Test;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class SQLiteManager {

    private SQLiteManager() {}

    /**
     * Returns a Read-Only Connection.
     */
    public static Connection getReadOnlyConnection() throws SQLException {
        // Reads the DB path from your qa.properties or uat.properties file
        String dbUrl = ConfigReader.get("db.url");

        Log.info("Establishing read-only connection to SQLite: " + dbUrl);

        SQLiteConfig config = new SQLiteConfig();
        config.setReadOnly(true);

        return DriverManager.getConnection(dbUrl, config.toProperties());
    }

    public static TestData getData(String query) {
        try (Connection conn = getReadOnlyConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            return new TestData(mapRowToMap(rs));

        } catch (Exception e) {
            Log.error("Database fetch failed for query: " + query, e);
            throw new RuntimeException(e);
        }

    }


    public static Map<String, String> mapRowToMap(ResultSet rs) throws SQLException {
        var rowMap = new HashMap<String, String>();
        ResultSetMetaData metaData = rs.getMetaData();
        int columnCount = metaData.getColumnCount();

        for (int i = 1; i <= columnCount; i++) {
            String columnName = metaData.getColumnName(i);
            String columnValue = rs.getString(i);
            rowMap.put(columnName, Optional.ofNullable(columnValue).orElse(""));
        }
        return rowMap;
    }

    /** Convenience: wraps {@link #mapRowToMap(ResultSet)} in TestData. */
    public static TestData mapRowToTestData(ResultSet rs) throws SQLException {
        return new TestData(mapRowToMap(rs));
    }
}