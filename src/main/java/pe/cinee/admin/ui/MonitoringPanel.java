package pe.cinee.admin.ui;

import pe.cinee.monitoring.MonitoringService;
import pe.cinee.service.CarteleraService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Panel de monitoreo de salud, memoria RAM JVM y métricas en tiempo real.
 */
public final class MonitoringPanel extends JPanel {

    private final JTextArea textArea = new JTextArea();

    public MonitoringPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(Ui.BG);
        setBorder(new EmptyBorder(24, 25, 24, 25));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Ui.label("Monitoreo de Salud y Métricas del Sistema", 24, true, Ui.TEXT), BorderLayout.WEST);
        JButton btnRefresh = Ui.button("Actualizar Métricas", Ui.RED);
        btnRefresh.addActionListener(e -> refreshData());
        head.add(btnRefresh, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);

        textArea.setEditable(false);
        textArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        textArea.setBackground(Ui.CARD);
        textArea.setForeground(new Color(165, 243, 252));
        textArea.setBorder(new EmptyBorder(16, 16, 16, 16));
        add(Ui.scroll(textArea), BorderLayout.CENTER);
        refreshData();
    }

    public void refreshData() {
        MonitoringService mon = MonitoringService.getInstance();
        var mem = mon.getMemorySnapshot();
        double hitRate = CarteleraService.getInstance().cacheHitRate();
        textArea.setText(String.format(
                "=== ESTADO DE SALUD (HEALTH CHECK) ===%n" +
                "Base de Datos MySQL : %s%n" +
                "Tiempo Activo       : %d segundos%n" +
                "Memoria Heap JVM    : %d MB / %d MB (%.1f%%)%n" +
                "Hilos Activos       : %d%n%n" +
                "=== MÉTRICAS DE RENDIMIENTO ===%n" +
                "JSON /health        : %s%n" +
                "JSON /metrics       : %s%n",
                mon.isDatabaseHealthy() ? "CONECTADA (UP)" : "DESCONECTADA (DOWN)",
                mon.getUptimeSeconds(),
                mem.usedMb(), mem.maxMb(), mem.usagePercent(),
                Thread.activeCount(),
                mon.toHealthJson(),
                mon.toMetricsJson(hitRate)
        ));
    }
}
