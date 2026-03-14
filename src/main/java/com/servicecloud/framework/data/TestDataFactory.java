package com.servicecloud.framework.data;

import com.servicecloud.framework.annotations.DbData;
import com.servicecloud.framework.annotations.ExcelData;
import com.servicecloud.framework.config.ConfigReader;
import com.servicecloud.framework.reporting.Log;
import com.servicecloud.framework.utils.ExcelUtils;
import org.testng.annotations.DataProvider;

import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TestDataFactory {

    private static final Predicate<String> HAS_TEXT = value -> value != null && !value.isBlank();
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$?\\{([^}]+)}");

    @DataProvider(name = "dbReader", parallel = true)
    public static Object[][] dataReader(Method method) {
        List<TestData> dataList = new ArrayList<>();
        String sql = resolvePlaceholders(buildQuery(method));

        Log.info("Executing Dynamic SQL: " + sql);

        try (Connection conn = SQLiteManager.getReadOnlyConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                dataList.add(new TestData(SQLiteManager.mapRowToMap(rs)));
            }

        } catch (Exception e) {
            Log.error("Database fetch failed for query: " + sql, e);
            throw new RuntimeException(e);
        }

        return dataList.stream()
                .map(testData -> new Object[]{testData})
                .toArray(Object[][]::new);
    }

    @DataProvider(name = "excelReader", parallel = true)
    public static Object[][] excelReader(Method method) {
        // 1. Get and validate annotation from the test method
        ExcelData excel = requireExcelAnnotation(method);
        String fileName = Optional.ofNullable(excel.file())
                .map(String::trim)
                .filter(HAS_TEXT)
                .orElseThrow(() -> new IllegalStateException("@ExcelData file is missing for method "
                        + method.getDeclaringClass().getSimpleName() + "." + method.getName()));

        // 2. Fetch the data using our new utility
        List<Map<String, String>> data = ExcelUtils.getExcelData(
                fileName,
                excel.sheet(),
                excel.columns()
        );

        // 3. Map to TestData objects for TestNG
        return data.stream()
                .map(map -> new Object[]{ new TestData(map) })
                .toArray(Object[][]::new);
    }

    private static ExcelData requireExcelAnnotation(Method method) {
        return Optional.ofNullable(method.getAnnotation(ExcelData.class))
                .orElseThrow(() -> new IllegalStateException("Missing @ExcelData on method "
                        + method.getDeclaringClass().getSimpleName() + "." + method.getName()
                        + " while using dataProvider 'excelReader'"));
    }

    private static String buildQuery(Method method) {
        DbData dbData = method.getAnnotation(DbData.class);
        if (dbData == null) {
            return "SELECT * FROM " + method.getName();
        }

        return Optional.of(dbData.query())
                .filter(HAS_TEXT)
                .orElseGet(() -> buildSelectQuery(method, dbData));
    }

    private static String buildSelectQuery(Method method, DbData dbData) {
        String columns = Optional.ofNullable(dbData.columns())
                .map(values -> Arrays.stream(values)
                        .filter(HAS_TEXT)
                        .toArray(String[]::new))
                .filter(values -> values.length > 0)
                .map(values -> String.join(", ", values))
                .orElse("*");
        String table = Optional.of(dbData.table())
                .filter(HAS_TEXT)
                .orElse(method.getName());

        StringBuilder sql = new StringBuilder("SELECT ")
                .append(columns)
                .append(" FROM ")
                .append(table);

        appendClauseIfPresent(sql, " WHERE ", dbData.where());
        appendClauseIfPresent(sql, " GROUP BY ", dbData.groupBy());
        appendClauseIfPresent(sql, " ORDER BY ", dbData.orderBy());

        return sql.toString();
    }

    private static void appendClauseIfPresent(StringBuilder sql, String clause, String value) {
        Optional.ofNullable(value)
                .filter(HAS_TEXT)
                .ifPresent(validValue -> sql.append(clause).append(validValue));
    }

    /**
     * Resolves ${key} placeholders from configuration values, for example: environment='${env}'.
     */
    private static String resolvePlaceholders(String sql) {
        Map<String, String> valuesByPlaceholder = extractPlaceholderValues(sql);
        String resolved = sql;

        for (Map.Entry<String, String> entry : valuesByPlaceholder.entrySet()) {
            resolved = resolved.replace(entry.getKey(), entry.getValue());
        }
        return resolved;
    }

    /**
     * Extracts every placeholder token and maps it to a config-backed value.
     */
    private static Map<String, String> extractPlaceholderValues(String sql) {
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(sql);
        Map<String, String> valuesByPlaceholder = new LinkedHashMap<>();

        while (matcher.find()) {
            String placeholderToken = matcher.group(0);
            String key = matcher.group(1).trim();
            String value = ConfigReader.get(key).replace("'", "''");
            valuesByPlaceholder.put(placeholderToken, value);
        }
        return valuesByPlaceholder;
    }
}