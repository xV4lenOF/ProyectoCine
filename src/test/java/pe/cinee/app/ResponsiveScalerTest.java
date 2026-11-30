package pe.cinee.app;

import interfaces.cartelera.PeliculasDisponibles;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;

class ResponsiveScalerTest {

    @Test
    void scalesNestedBorderLayoutPanelToFullHd() {
        JPanel root = new JPanel(new BorderLayout());
        PeliculasDisponibles pd = new PeliculasDisponibles();
        root.add(pd, BorderLayout.CENTER);

        ResponsiveScaler.scaleRootToSize(root, 1920, 1080);

        assertEquals(1920, pd.getWidth());
        assertEquals(1080, pd.getHeight());
        assertTrue(pd.getComponentCount() > 0);
        assertTrue(pd.getComponent(0).getHeight() > 800,
                "El panel interno de PeliculasDisponibles debe escalar a >800px, pero fue " + pd.getComponent(0).getHeight());
    }
}
