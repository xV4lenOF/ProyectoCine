package CLASES;

import javax.swing.JComponent;
import javax.swing.JFrame;
import pe.cinee.app.ResponsiveScaler;

/**
 * Punto único de navegación entre pantallas para toda la aplicación
 * (Cartelera, Horarios, Asientos, Boletos, Dulcería y Pago).
 * Escala dinámicamente cada pantalla para llenar el 100% de la ventana sin bordes.
 */
public class Navegador {

    private static final Pila<JComponent> historial = new Pila<>();

    public static void irA(JFrame frame, JComponent nuevaPantalla) {
        historial.apilar((JComponent) frame.getContentPane());
        nuevaPantalla.doLayout();
        ResponsiveScaler.install(frame, nuevaPantalla);
        frame.revalidate();
        frame.repaint();
    }

    public static void regresar(JFrame frame) {
        if (historial.estaVacia()) {
            return;
        }
        JComponent anterior = historial.desapilar();
        ResponsiveScaler.install(frame, anterior);
        frame.revalidate();
        frame.repaint();
    }

    public static boolean hayHistorial() {
        return !historial.estaVacia();
    }
}
