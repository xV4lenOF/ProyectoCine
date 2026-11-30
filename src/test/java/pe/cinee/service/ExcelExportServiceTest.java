package pe.cinee.service;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import pe.cinee.admin.model.SaleRecord;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExcelExportServiceTest {

    @Test
    void exportSalesToBytes_generatesValidXlsxWorkbook() throws Exception {
        SaleRecord rec = new SaleRecord(
                "V-100", LocalDateTime.now(), "Carlos Ruiz", "71234567",
                "carlos@utp.edu.pe", "999111222", "SCREAM 7", "HOY", "07:00 PM",
                "SALA-1", "1", "A1, A2", "Yape", new BigDecimal("44.00"),
                "CONFIRMADA", "TKT-100", "QR-100", "FUN-1"
        );

        byte[] bytes = new ExcelExportService().exportSalesToBytes(List.of(rec));
        assertTrue(bytes.length > 0);

        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals("Ventas Cinee", wb.getSheetName(0));
            assertEquals("V-100", wb.getSheetAt(0).getRow(1).getCell(0).getStringCellValue());
            assertEquals(44.0, wb.getSheetAt(0).getRow(1).getCell(11).getNumericCellValue(), 0.01);
        }
    }
}
