package pe.cinee.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidationServiceTest {

    @Test
    void validatesDocumentsCorrectly() {
        assertTrue(ValidationService.isValidDocument("DNI", "71234567"));
        assertFalse(ValidationService.isValidDocument("DNI", "123"));
        assertTrue(ValidationService.isValidDocument("RUC", "20123456789"));
        assertFalse(ValidationService.isValidDocument("RUC", "20123"));
        assertTrue(ValidationService.isValidDocument("CE", "AB12345678"));
    }

    @Test
    void validatesEmailPhoneAndSeats() {
        assertTrue(ValidationService.isValidEmail("usuario@utp.edu.pe"));
        assertFalse(ValidationService.isValidEmail("correo_invalido"));
        assertTrue(ValidationService.isValidPhone("999888777"));
        assertFalse(ValidationService.isValidPhone("12345678"));
        assertFalse(ValidationService.isValidPhone("123"));
        assertTrue(ValidationService.isValidSeatCode("A1"));
        assertTrue(ValidationService.isValidSeatCode("F8"));
        assertFalse(ValidationService.isValidSeatCode("Z99"));
    }

    @Test
    void sanitizesXssAndSpreadsheetFormulaInjection() {
        String xss = "<script>alert(\"xss\")</script> Juan";
        assertEquals("scriptalert(xss)/script Juan", ValidationService.sanitizeText(xss));

        assertEquals("'=CMD|' /C calc'!A0", ValidationService.sanitizeSpreadsheetCell("=CMD|' /C calc'!A0"));
        assertEquals("'+123", ValidationService.sanitizeSpreadsheetCell("+123"));
        assertEquals("Juan Perez", ValidationService.sanitizeSpreadsheetCell("Juan Perez"));
    }
}
