package com.servicecloud.framework.utils;

import com.servicecloud.framework.reporting.Log;
import org.apache.poi.ss.usermodel.*;

import java.nio.file.Path;
import java.util.*;

public final class ExcelUtils {

    private ExcelUtils() {}

    /**
     * Reads Excel data into a List of Maps.
     * @param fileName Name of file in src/test/resources
     * @param sheetName Name of sheet (null or empty defaults to first sheet)
     * @param columnFilter Array of column headers to include (null or empty includes all)
     */
    public static List<Map<String, String>> getExcelData(String fileName, String sheetName, String[] columnFilter) {
        List<Map<String, String>> dataList = new ArrayList<>();

        // Resolve cross-platform path
        Path filePath = Path.of(System.getProperty("user.dir"), "src", "test", "resources", fileName);
        Log.info("Accessing Excel data from: " + filePath);

        try (Workbook workbook = WorkbookFactory.create(filePath.toFile())) {
            // Logic: Use provided sheet name, otherwise default to index 0
            Sheet sheet = (sheetName == null || sheetName.isEmpty())
                    ? workbook.getSheetAt(0)
                    : workbook.getSheet(sheetName);

            if (sheet == null) throw new RuntimeException("Sheet not found: " + sheetName);

            Row headerRow = sheet.getRow(0);
            int totalCols = headerRow.getLastCellNum();

            // Handle Column Filtering
            Set<String> columnsToInclude = (columnFilter != null && columnFilter.length > 0)
                    ? new HashSet<>(Arrays.asList(columnFilter))
                    : null;

            // Loop through rows (start at 1 to skip header)
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                Map<String, String> rowMap = new HashMap<>();
                for (int j = 0; j < totalCols; j++) {
                    String headerName = headerRow.getCell(j).getStringCellValue().trim();

                    // If no filter is set, or if this header is in the filter list
                    if (columnsToInclude == null || columnsToInclude.contains(headerName)) {
                        Cell cell = row.getCell(j);
                        rowMap.put(headerName, getCellValueAsString(cell));
                    }
                }
                dataList.add(rowMap);
            }
        } catch (Exception e) {
            Log.error("Failed to read Excel file: " + fileName, e);
            throw new RuntimeException(e);
        }
        return dataList;
    }

    /**
     * Converts various Excel cell types to String cleanly.
     */
    private static String getCellValueAsString(Cell cell) {
        if (cell == null) return "";

        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> {
                if (DateUtil.isCellDateFormatted(cell)) {
                    yield cell.getDateCellValue().toString();
                }
                double val = cell.getNumericCellValue();
                // If it's a whole number (like an ID), remove the .0
                yield (val % 1 == 0) ? String.valueOf((long) val) : String.valueOf(val);
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> cell.getCellFormula();
            default -> "";
        };
    }
}