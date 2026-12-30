package com.eventhub.report.service;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/** Ghi các bảng đơn giản ra .xlsx: số giữ kiểu số để cộng được, còn lại là chữ (không bao giờ là công thức). */
public final class ExcelWriter {

    private static final int COLUMN_WIDTH = 22 * 256;

    private ExcelWriter() {
    }

    public record Table(String name, List<String> headers, List<List<Object>> rows) {
    }

    public static byte[] write(Table... tables) {
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle bold = boldStyle(workbook);
            for (Table table : tables) {
                Sheet sheet = workbook.createSheet(table.name());
                writeRow(sheet, 0, table.headers(), bold);
                for (int i = 0; i < table.headers().size(); i++) {
                    sheet.setColumnWidth(i, COLUMN_WIDTH);
                }
                sheet.createFreezePane(0, 1);
                int index = 1;
                for (List<Object> row : table.rows()) {
                    writeRow(sheet, index++, row, null);
                }
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Export failed", e);
        }
    }

    private static void writeRow(Sheet sheet, int index, List<?> values, CellStyle style) {
        Row row = sheet.createRow(index);
        for (int i = 0; i < values.size(); i++) {
            Cell cell = row.createCell(i);
            Object value = values.get(i);
            if (value instanceof Number number) {
                cell.setCellValue(number.doubleValue());
            } else {
                cell.setCellValue(value == null ? "" : value.toString());
            }
            if (style != null) {
                cell.setCellStyle(style);
            }
        }
    }

    private static CellStyle boldStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        return style;
    }
}
