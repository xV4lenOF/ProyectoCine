package pe.cinee.service;

import CLASES.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.cinee.dao.VentaDAO;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VentaServiceTest {

    @Mock
    private VentaDAO ventaDAO;

    @Test
    void registrarVenta_asientoDisponible_persisteEnDao() throws Exception {
        VentaService service = new VentaService(ventaDAO);

        Pelicula p = new Pelicula(1, "SCREAM 7", "Sinopsis", "1h 54m", "+16", "/img.jpg", new String[][]{{"02:10 PM"}});
        Sala sala = new Sala("SALA-1", 1, 60);
        Funcion funcion = new Funcion("FUN-1", "HOY", "02:10 PM", p, sala);
        Preventa preventa = new Preventa();
        preventa.setFuncion(funcion);
        preventa.agregarAsiento(new Asiento("A1", "A1", "Ocupado"));
        Entrada entrada = new Entrada("ENT-1", "General", 22.0, "General");
        Detalle_Venta det = new Detalle_Venta("DET-1", entrada, 1);
        Venta venta = new Venta("V-001", preventa);
        venta.agregarDetalle(det);
        Cliente cliente = new Cliente("71234567", "Ana Torres", "ana@utp.edu.pe", "999888777");
        Ticket ticket = new Ticket("T-001", "QR-001", venta);

        when(ventaDAO.obtenerAsientosVendidos(1, "HOY", "02:10 PM", "SALA-1")).thenReturn(Set.of("B2"));

        service.registrarVenta(venta, cliente, "DNI", "Yape", ticket);

        verify(ventaDAO, times(1)).guardarVenta(venta, cliente, "DNI", "Yape", ticket);
    }

    @Test
    void registrarVenta_asientoYaOcupado_lanzaExcepcionYNoGuarda() throws Exception {
        VentaService service = new VentaService(ventaDAO);

        Pelicula p = new Pelicula(1, "SCREAM 7", "Sinopsis", "1h 54m", "+16", "/img.jpg", new String[][]{{"02:10 PM"}});
        Sala sala = new Sala("SALA-1", 1, 60);
        Funcion funcion = new Funcion("FUN-1", "HOY", "02:10 PM", p, sala);
        Preventa preventa = new Preventa();
        preventa.setFuncion(funcion);
        preventa.agregarAsiento(new Asiento("A1", "A1", "Ocupado"));
        Entrada entrada = new Entrada("ENT-1", "General", 22.0, "General");
        Venta venta = new Venta("V-002", preventa);
        venta.agregarDetalle(new Detalle_Venta("DET-2", entrada, 1));
        Cliente cliente = new Cliente("71234567", "Ana Torres", "ana@utp.edu.pe", "999888777");

        when(ventaDAO.obtenerAsientosVendidos(1, "HOY", "02:10 PM", "SALA-1")).thenReturn(Set.of("A1"));

        assertThrows(IllegalStateException.class,
                () -> service.registrarVenta(venta, cliente, "DNI", "Yape", null));

        verify(ventaDAO, never()).guardarVenta(any(), any(), any(), any(), any());
    }
}
