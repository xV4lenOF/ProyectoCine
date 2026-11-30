package pe.cinee.dao;

import CLASES.Cliente;
import CLASES.Ticket;
import CLASES.Venta;

import java.sql.SQLException;
import java.util.Set;

/**
 * Contrato DAO para persistencia transaccional de ventas y consulta de asientos.
 * Aplica el principio de Inversión de Dependencias (SOLID - DIP).
 */
public interface VentaDAO {

    /**
     * Persiste una venta completa (cliente, función, encabezado, detalles y asientos)
     * dentro de una única transacción ACID.
     *
     * @param venta         Entidad venta con detalles y total
     * @param cliente       Datos del cliente comprador
     * @param tipoDocumento Tipo de documento (DNI, CE, RUC, etc.)
     * @param metodoPago    Método de pago elegido (Tarjeta, Yape, Efectivo)
     * @param ticket        Comprobante/ticket generado
     * @throws SQLException si ocurre un error en base de datos
     */
    void guardarVenta(Venta venta, Cliente cliente, String tipoDocumento,
                      String metodoPago, Ticket ticket) throws SQLException;

    /**
     * Obtiene el conjunto de códigos de asiento ya vendidos para una función específica.
     *
     * @param peliculaId ID de la película
     * @param fecha      Fecha de la función
     * @param hora       Hora de la función
     * @param salaCodigo Código de sala
     * @return Conjunto de códigos de asiento ocupados
     * @throws SQLException si ocurre un error de consulta
     */
    Set<String> obtenerAsientosVendidos(int peliculaId, String fecha,
                                        String hora, String salaCodigo) throws SQLException;
}
