package pe.cinee.dao;

import CLASES.Asiento;
import CLASES.Cliente;
import CLASES.Detalle_Venta;
import CLASES.Funcion;
import CLASES.Pelicula;
import CLASES.Preventa;
import CLASES.Producto;
import CLASES.Sala;
import CLASES.Ticket;
import CLASES.Venta;
import com.google.common.base.Preconditions;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.cinee.admin.Database;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.HashSet;
import java.util.Set;

/**
 * Implementación MySQL de {@link VentaDAO}.
 * Centraliza la conexión compartida de {@link Database} y utiliza consultas
 * parametrizadas (PreparedStatement) para prevenir inyección SQL.
 */
public class MySqlVentaDAO implements VentaDAO {

    private static final Logger LOG = LoggerFactory.getLogger(MySqlVentaDAO.class);

    @Override
    public void guardarVenta(Venta venta, Cliente cliente, String tipoDocumento,
                             String metodoPago, Ticket ticket) throws SQLException {
        Preconditions.checkArgument(venta != null, "No se puede guardar una venta vacía.");
        LOG.info("Iniciando transacción de venta ID={}", venta.getVentaID());

        try (Connection c = openConnection()) {
            c.setAutoCommit(false);
            try {
                Long clienteId = insertarCliente(c, cliente, tipoDocumento);
                Preventa preventa = venta.getPreventa();
                Funcion funcion = preventa == null ? null : preventa.getFuncion();
                String codigoFuncion = prepararFuncion(c, funcion);
                String salaCodigo = funcion != null && funcion.getSala() != null ? funcion.getSala().getSalaID() : null;
                Integer salaNumero = funcion != null && funcion.getSala() != null ? funcion.getSala().getNumero() : null;
                String peliTitulo = funcion != null && funcion.getPelicula() != null ? funcion.getPelicula().getTitulo() : null;
                String fechaFuncion = funcion == null ? null : funcion.getFecha();
                String horaFuncion = funcion == null ? null : funcion.getHora();

                String insertVenta = """
                    INSERT INTO ventas (
                        venta_id, fecha_venta, cliente_id, codigo_funcion,
                        cliente_tipo_documento_snapshot, cliente_documento_snapshot,
                        cliente_nombre_snapshot, cliente_email_snapshot, cliente_telefono_snapshot,
                        pelicula_titulo_snapshot, fecha_funcion_snapshot, hora_funcion_snapshot,
                        codigo_sala_snapshot, numero_sala_snapshot, ticket_codigo, qr_codigo,
                        metodo_pago, total, estado
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'CONFIRMADA')
                    """;
                try (PreparedStatement ps = c.prepareStatement(insertVenta)) {
                    ps.setString(1, venta.getVentaID());
                    ps.setTimestamp(2, new Timestamp(venta.getFecha().getTime()));
                    if (clienteId == null) ps.setNull(3, java.sql.Types.BIGINT); else ps.setLong(3, clienteId);
                    if (codigoFuncion == null) ps.setNull(4, java.sql.Types.VARCHAR); else ps.setString(4, codigoFuncion);
                    ps.setString(5, tipoDocumento);
                    ps.setString(6, cliente == null ? null : cliente.getUsuarioID());
                    ps.setString(7, cliente == null ? null : cliente.getNombre());
                    ps.setString(8, cliente == null ? null : cliente.getEmail());
                    ps.setString(9, cliente == null ? null : cliente.getTelefono());
                    ps.setString(10, peliTitulo);
                    ps.setString(11, fechaFuncion);
                    ps.setString(12, horaFuncion);
                    ps.setString(13, salaCodigo);
                    if (salaNumero == null) ps.setNull(14, java.sql.Types.INTEGER); else ps.setInt(14, salaNumero);
                    ps.setString(15, ticket == null ? null : ticket.getTicketID());
                    ps.setString(16, ticket == null ? null : ticket.getCodigoQR());
                    ps.setString(17, StringUtils.defaultIfBlank(metodoPago, "No registrado"));
                    ps.setBigDecimal(18, BigDecimal.valueOf(venta.getTotal()).setScale(2, RoundingMode.HALF_UP));
                    ps.executeUpdate();
                }

                String insertDetail = """
                    INSERT INTO venta_detalles
                    (venta_id, producto_codigo, producto_nombre, categoria, cantidad, precio_unitario, subtotal)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;
                try (PreparedStatement ps = c.prepareStatement(insertDetail)) {
                    for (Detalle_Venta d : venta.getDetalles()) {
                        Producto product = d.getProducto();
                        String productId = product == null ? "PRODUCTO" : StringUtils.defaultIfBlank(product.getProductoID(), "PRODUCTO");
                        String name = product == null ? "Producto" : StringUtils.defaultIfBlank(product.getNombre(), "Producto");
                        String category = categoryOf(product);
                        BigDecimal subtotal = BigDecimal.valueOf(d.getSubTotal()).setScale(2, RoundingMode.HALF_UP);
                        BigDecimal unit = d.getCantidad() > 0
                                ? subtotal.divide(BigDecimal.valueOf(d.getCantidad()), 2, RoundingMode.HALF_UP)
                                : BigDecimal.ZERO;
                        upsertProduct(c, productId, name, category, unit);
                        ps.setString(1, venta.getVentaID());
                        ps.setString(2, productId);
                        ps.setString(3, name);
                        ps.setString(4, category);
                        ps.setInt(5, d.getCantidad());
                        ps.setBigDecimal(6, unit);
                        ps.setBigDecimal(7, subtotal);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                if (preventa != null && codigoFuncion != null && preventa.getAsientos() != null) {
                    String insertSeat = "INSERT INTO venta_asientos (venta_id, codigo_funcion, codigo_asiento, codigo_sala_snapshot) VALUES (?, ?, ?, ?)";
                    try (PreparedStatement ps = c.prepareStatement(insertSeat)) {
                        for (Asiento seat : preventa.getAsientos()) {
                            ps.setString(1, venta.getVentaID());
                            ps.setString(2, codigoFuncion);
                            ps.setString(3, seat.getNumero());
                            ps.setString(4, salaCodigo);
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }
                c.commit();
                LOG.info("Venta {} confirmada exitosamente en MySQL. Total={}", venta.getVentaID(), venta.getTotal());
            } catch (SQLException | RuntimeException ex) {
                try {
                    c.rollback();
                    LOG.warn("Rollback ejecutado para venta {}: {}", venta.getVentaID(), ex.getMessage());
                } catch (SQLException ignored) {
                }
                throw ex;
            }
        }
    }

    @Override
    public Set<String> obtenerAsientosVendidos(int peliculaId, String fecha,
                                               String hora, String salaCodigo) throws SQLException {
        Set<String> seats = new HashSet<>();
        String sql = """
            SELECT va.codigo_asiento
            FROM venta_asientos va
            JOIN funciones f ON f.codigo_funcion = va.codigo_funcion
            JOIN ventas v ON v.venta_id = va.venta_id
            WHERE f.pelicula_id = ? AND f.fecha_funcion = ? AND f.hora_funcion = ?
              AND f.codigo_sala = ? AND v.estado <> 'ANULADA'
            """;
        try (Connection c = openConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, peliculaId);
            ps.setString(2, fecha);
            ps.setString(3, hora);
            ps.setString(4, salaCodigo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    seats.add(rs.getString(1));
                }
            }
        }
        return seats;
    }

    private Connection openConnection() throws SQLException {
        try {
            return Database.connect();
        } catch (IOException ex) {
            throw new SQLException("No se pudo leer la configuración de base de datos.", ex);
        }
    }

    private Long insertarCliente(Connection c, Cliente cliente, String tipoDocumento) throws SQLException {
        if (cliente == null) return null;
        String sql = """
            INSERT INTO clientes (tipo_documento, documento, nombre, email, telefono)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                cliente_id = LAST_INSERT_ID(cliente_id),
                nombre = VALUES(nombre),
                email = VALUES(email),
                telefono = VALUES(telefono)
            """;
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tipoDocumento);
            ps.setString(2, cliente.getUsuarioID());
            ps.setString(3, cliente.getNombre());
            ps.setString(4, cliente.getEmail());
            ps.setString(5, cliente.getTelefono());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }

    private String prepararFuncion(Connection c, Funcion funcion) throws SQLException {
        if (funcion == null || funcion.getPelicula() == null || funcion.getSala() == null) return null;
        Pelicula movie = funcion.getPelicula();
        Sala room = funcion.getSala();
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO peliculas (pelicula_id, titulo) VALUES (?, ?) ON DUPLICATE KEY UPDATE titulo=VALUES(titulo)")) {
            ps.setInt(1, movie.getId());
            ps.setString(2, movie.getTitulo());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO salas (codigo_sala, numero_sala, capacidad) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE capacidad=VALUES(capacidad)")) {
            ps.setString(1, room.getSalaID());
            ps.setInt(2, room.getNumero());
            ps.setInt(3, room.getCapacidad());
            ps.executeUpdate();
        }
        String realSalaCodigo = room.getSalaID();
        try (PreparedStatement ps = c.prepareStatement("SELECT codigo_sala FROM salas WHERE numero_sala = ? LIMIT 1")) {
            ps.setInt(1, room.getNumero());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) realSalaCodigo = rs.getString(1);
            }
        }
        String code = movie.getId() + "|" + StringUtils.defaultIfBlank(funcion.getFecha(), "SIN_FECHA")
                + "|" + StringUtils.defaultIfBlank(funcion.getHora(), "SIN_HORA") + "|" + realSalaCodigo;
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO funciones (codigo_funcion, funcion_id_origen, pelicula_id, codigo_sala, fecha_funcion, hora_funcion) VALUES (?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE funcion_id_origen=VALUES(funcion_id_origen), pelicula_id=VALUES(pelicula_id), codigo_sala=VALUES(codigo_sala), fecha_funcion=VALUES(fecha_funcion), hora_funcion=VALUES(hora_funcion)")) {
            ps.setString(1, code);
            ps.setString(2, funcion.getFuncionID());
            ps.setInt(3, movie.getId());
            ps.setString(4, realSalaCodigo);
            ps.setString(5, funcion.getFecha());
            ps.setString(6, funcion.getHora());
            ps.executeUpdate();
        }
        return code;
    }

    private void upsertProduct(Connection c, String code, String name, String category, BigDecimal price) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO productos (producto_codigo, nombre, categoria, precio_referencia) VALUES (?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE nombre=VALUES(nombre), categoria=VALUES(categoria), precio_referencia=VALUES(precio_referencia)")) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, category);
            ps.setBigDecimal(4, price);
            ps.executeUpdate();
        }
    }

    private String categoryOf(Producto product) {
        if (product == null) return "OTRO";
        String simple = product.getClass().getSimpleName().toUpperCase();
        if (simple.contains("ENTRADA")) return "ENTRADA";
        if (simple.contains("COMBO")) return "COMBO";
        if (simple.contains("BEBIDA")) return "BEBIDA";
        if (simple.contains("SNACK")) return "SNACK";
        return "DULCERIA";
    }
}
