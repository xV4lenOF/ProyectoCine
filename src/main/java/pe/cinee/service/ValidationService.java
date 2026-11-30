package pe.cinee.service;

import com.google.common.base.Preconditions;
import org.apache.commons.lang3.StringUtils;

import java.util.regex.Pattern;

/**
 * Servicio de validación y sanitización de entradas usando Apache Commons Lang y Guava.
 * Protege contra XSS, inyección de fórmulas en Excel/CSV e inconsistencias de dominio.
 */
public final class ValidationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern DNI_PATTERN = Pattern.compile("^\\d{8}$");
    private static final Pattern RUC_PATTERN = Pattern.compile("^\\d{11}$");
    private static final Pattern CE_PATTERN = Pattern.compile("^[A-Za-z0-9]{9,12}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{9}$");
    private static final Pattern SEAT_PATTERN = Pattern.compile("^[A-J](?:1[0-2]|[1-9])$");

    private ValidationService() {
    }

    public static boolean isValidDocument(String tipoDocumento, String documento) {
        if (StringUtils.isAnyBlank(tipoDocumento, documento)) return false;
        String doc = StringUtils.trim(documento);
        return switch (tipoDocumento.trim().toUpperCase()) {
            case "DNI" -> DNI_PATTERN.matcher(doc).matches();
            case "RUC" -> RUC_PATTERN.matcher(doc).matches();
            case "CE", "PASAPORTE" -> CE_PATTERN.matcher(doc).matches();
            default -> doc.length() >= 6 && doc.length() <= 20;
        };
    }

    public static boolean isValidEmail(String email) {
        return StringUtils.isNotBlank(email) && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPhone(String phone) {
        return StringUtils.isNotBlank(phone) && PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    public static boolean isValidSeatCode(String seatCode) {
        return StringUtils.isNotBlank(seatCode) && SEAT_PATTERN.matcher(seatCode.trim().toUpperCase()).matches();
    }

    public static String sanitizeText(String input) {
        if (input == null) return "";
        String cleaned = StringUtils.trimToEmpty(input)
                .replace("<", "")
                .replace(">", "")
                .replace("\"", "")
                .replace("'", "");
        return StringUtils.normalizeSpace(cleaned);
    }

    /** Neutraliza prefijos peligrosos (=, +, -, @) al exportar a CSV/Excel. */
    public static String sanitizeSpreadsheetCell(String value) {
        String s = StringUtils.defaultString(value);
        if (!s.isEmpty() && (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@"))) {
            return "'" + s;
        }
        return s;
    }

    public static double requirePositiveAmount(double amount, String fieldName) {
        Preconditions.checkArgument(amount > 0, "%s debe ser mayor a cero.", fieldName);
        return amount;
    }
}
