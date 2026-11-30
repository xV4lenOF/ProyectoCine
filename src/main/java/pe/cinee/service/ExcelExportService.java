package pe.cinee.service;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.cinee.admin.model.SaleRecord;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Servicio de exportación de reportes gerenciales a Excel (.xlsx) usando Apache POI.
 */
public final class ExcelExportService {

    private static final Logger LOG = LoggerFactory.getLogger(ExcelExportService.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public byte[] exportSalesToBytes(List<SaleRecord> sales) throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Ventas Cinee");

            CellStyle headerStyle = wb.createCellStyle();
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_RED.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);

            CellStyle moneyStyle = wb.createCellStyle();
            moneyStyle.setDataFormat(wb.createDataFormat().getFormat("\"S/ \"#,##0.00"));

            String[] headers = {
                "ID Venta", "Fecha", "Cliente", "Documento", "Película",
                "Función", "Sala", "Asientos", "Método Pago", "Estado", "Ticket", "Total (S/)"
            };
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            BigDecimal sum = BigDecimal.ZERO;
            for (SaleRecord s : sales) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.id()));
                row.createCell(1).setCellValue(s.date() == null ? "" : s.date().format(FMT));
                row.createCell(2).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.customer()));
                row.createCell(3).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.document()));
                row.createCell(4).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.movie()));
                row.createCell(5).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.functionDate() + " " + s.functionTime()));
                row.createCell(6).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.roomNumber()));
                row.createCell(7).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.seats()));
                row.createCell(8).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.payment()));
                row.createCell(9).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.state()));
                row.createCell(10).setCellValue(ValidationService.sanitizeSpreadsheetCell(s.ticketCode()));

                BigDecimal total = s.total() == null ? BigDecimal.ZERO : s.total();
                Cell totalCell = row.createCell(11);
                totalCell.setCellValue(total.doubleValue());
                totalCell.setCellStyle(moneyStyle);
                sum = sum.add(total);
            }

            Row totalRow = sheet.createRow(rowIdx);
            Cell lbl = totalRow.createCell(10);
            lbl.setCellValue("TOTAL:");
            Cell val = totalRow.createCell(11);
            val.setCellValue(sum.doubleValue());
            val.setCellStyle(moneyStyle);

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            wb.write(out);
            LOG.info("Reporte Excel generado con {} registros de venta.", sales.size());
            return out.toByteArray();
        }
    }

    public void exportSalesToFile(List<SaleRecord> sales, Path target) throws IOException {
        byte[] bytes = exportSalesToBytes(sales);
        if (target.getParent() != null) Files.createDirectories(target.getParent());
        try (OutputStream os = Files.newOutputStream(target)) {
            os.write(bytes);
        }
    }
}
