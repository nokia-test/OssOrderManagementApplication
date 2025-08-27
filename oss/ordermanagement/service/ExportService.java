// Export Service
package com.oss.ordermanagement.service;

import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.oss.ordermanagement.dto.OrderDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@Slf4j
public class ExportService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public byte[] exportOrders(List<OrderDto> orders, String format) {
        log.info("Exporting {} orders in {} format", orders.size(), format);

        try {
            return switch (format.toLowerCase()) {
                case "csv" -> exportToCsv(orders);
                case "excel", "xlsx" -> exportToExcel(orders);
                default -> throw new IllegalArgumentException("Unsupported export format: " + format);
            };
        } catch (Exception e) {
            log.error("Error exporting orders: {}", e.getMessage(), e);
            throw new RuntimeException("Export failed: " + e.getMessage(), e);
        }
    }

    private byte[] exportToCsv(List<OrderDto> orders) throws IOException {
        CsvMapper mapper = new CsvMapper();
        CsvSchema schema = CsvSchema.builder()
                .addColumn("Order ID")
                .addColumn("Customer ID")
                .addColumn("Customer Name")
                .addColumn("Status")
                .addColumn("Created On")
                .addColumn("Updated On")
                .addColumn("Created By")
                .addColumn("Description")
                .addColumn("Total Tasks")
                .addColumn("Completed Tasks")
                .addColumn("Failed Tasks")
                .setUseHeader(true)
                .build();

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try (var writer = mapper.writer(schema).writeValues(outputStream)) {
            for (OrderDto order : orders) {
                writer.write(new Object[]{
                        order.getOrderId(),
                        order.getCustomerId(),
                        order.getCustomerName(),
                        order.getStatus(),
                        order.getCreatedOn() != null ? order.getCreatedOn().format(DATE_FORMATTER) : "",
                        order.getUpdatedOn() != null ? order.getUpdatedOn().format(DATE_FORMATTER) : "",
                        order.getCreatedBy(),
                        order.getDescription(),
                        order.getTotalTasks(),
                        order.getCompletedTasks(),
                        order.getFailedTasks()
                });
            }
        }

        return outputStream.toByteArray();
    }

    private byte[] exportToExcel(List<OrderDto> orders) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Orders");

            // Create header style
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Create header row
            Row headerRow = sheet.createRow(0);
            String[] headers = {
                    "Order ID", "Customer ID", "Customer Name", "Status", "Created On",
                    "Updated On", "Created By", "Description", "Total Tasks",
                    "Completed Tasks", "Failed Tasks"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Create data rows
            int rowNum = 1;
            for (OrderDto order : orders) {
                Row row = sheet.createRow(rowNum++);

                row.createCell(0).setCellValue(order.getOrderId());
                row.createCell(1).setCellValue(order.getCustomerId());
                row.createCell(2).setCellValue(order.getCustomerName() != null ? order.getCustomerName() : "");
                row.createCell(3).setCellValue(order.getStatus() != null ? order.getStatus().toString() : "");
                row.createCell(4).setCellValue(order.getCreatedOn() != null ? order.getCreatedOn().format(DATE_FORMATTER) : "");
                row.createCell(5).setCellValue(order.getUpdatedOn() != null ? order.getUpdatedOn().format(DATE_FORMATTER) : "");
                row.createCell(6).setCellValue(order.getCreatedBy() != null ? order.getCreatedBy() : "");
                row.createCell(7).setCellValue(order.getDescription() != null ? order.getDescription() : "");
                row.createCell(8).setCellValue(order.getTotalTasks());
                row.createCell(9).setCellValue(order.getCompletedTasks());
                row.createCell(10).setCellValue(order.getFailedTasks());
            }

            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }
}