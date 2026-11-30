package pe.cinee.service;

import CLASES.Asiento;
import CLASES.Cliente;
import CLASES.Ticket;
import CLASES.Venta;
import com.google.common.base.Preconditions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.cinee.dao.VentaDAO;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

/**
 * Servicio de dominio para el procesamiento de ventas (MVC + SOLID).
 * Valida reglas de negocio, verifica disponibilidad de asientos y coordina la persistencia DAO.
 */
public class VentaService {

    private static final Logger LOG = LoggerFactory.getLogger(VentaService.class);
    private final VentaDAO ventaDAO;

    public VentaService(VentaDAO ventaDAO) {
        this.ventaDAO = Preconditions.checkNotNull(ventaDAO, "VentaDAO no puede ser nulo.");
    }

    /**
     * Registra una venta validando los datos del cliente, el monto total y la disponibilidad de asientos.
     */
    public void registrarVenta(Venta venta, Cliente cliente, String tipoDocumento,
                               String metodoPago, Ticket ticket) throws SQLException {
        Preconditions.checkArgument(venta != null, "La venta es obligatoria.");
        ValidationService.requirePositiveAmount(venta.getTotal(), "Total de venta");

        if (cliente != null) {
            Preconditions.checkArgument(
                    ValidationService.isValidDocument(tipoDocumento, cliente.getUsuarioID()),
                    "Número de documento inválido para el tipo " + tipoDocumento);
            if (cliente.getEmail() != null && !cliente.getEmail().isBlank()) {
                Preconditions.checkArgument(
                        ValidationService.isValidEmail(cliente.getEmail()),
                        "Formato de correo electrónico inválido.");
            }
        }

        if (venta.getPreventa() != null && venta.getPreventa().getFuncion() != null
                && venta.getPreventa().getAsientos() != null && !venta.getPreventa().getAsientos().isEmpty()) {
            var funcion = venta.getPreventa().getFuncion();
            if (funcion.getPelicula() != null && funcion.getSala() != null) {
                Set<String> ocupados = ventaDAO.obtenerAsientosVendidos(
                        funcion.getPelicula().getId(),
                        funcion.getFecha(),
                        funcion.getHora(),
                        funcion.getSala().getSalaID());
                List<Asiento> solicitados = venta.getPreventa().getAsientos();
                for (Asiento a : solicitados) {
                    if (ocupados.contains(a.getNumero())) {
                        throw new IllegalStateException("El asiento " + a.getNumero() + " ya fue vendido.");
                    }
                }
            }
        }

        ventaDAO.guardarVenta(venta, cliente, tipoDocumento, metodoPago, ticket);
        LOG.info("VentaService procesó exitosamente la venta {}", venta.getVentaID());
    }

    public Set<String> consultarAsientosOcupados(int peliculaId, String fecha, String hora, String salaCodigo)
            throws SQLException {
        return ventaDAO.obtenerAsientosVendidos(peliculaId, fecha, hora, salaCodigo);
    }
}
