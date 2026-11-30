package CLASES;

import pe.cinee.dao.MySqlVentaDAO;
import pe.cinee.dao.VentaDAO;

import java.sql.SQLException;
import java.util.Set;

/**
 * Fachada de compatibilidad para las interfaces Swing del módulo cliente.
 * Delega la persistencia real a {@link MySqlVentaDAO}.
 */
public final class PersistenciaVentasMySQL {

    private static final VentaDAO DAO = new MySqlVentaDAO();

    private PersistenciaVentasMySQL() {
    }

    public static void guardarVenta(Venta venta, Cliente cliente, String tipoDocumento,
                                    String metodoPago, Ticket ticket) throws SQLException {
        DAO.guardarVenta(venta, cliente, tipoDocumento, metodoPago, ticket);
    }

    public static Set<String> obtenerAsientosVendidos(int peliculaId, String fecha,
                                                      String hora, String salaCodigo) throws SQLException {
        return DAO.obtenerAsientosVendidos(peliculaId, fecha, hora, salaCodigo);
    }
}
