package pe.cinee.app;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.cinee.admin.ui.ConnectionDialog;
import pe.cinee.admin.ui.LoginFrame;
import pe.cinee.admin.ui.Ui;
import pe.cinee.desktop.LlamaCinemaFrame;
import pe.cinee.maintenance.MaintenanceScheduler;
import pe.cinee.monitoring.MonitoringService;
import pe.cinee.web.WebServer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.net.URI;

/**
 * Punto de entrada único de la plataforma unificada Cinee (Desktop Swing + Web + Monitoreo + Mantenimiento).
 * Ejecuta todos los módulos dentro de una sola JVM para optimizar el consumo de memoria RAM.
 */
public final class CineeLauncher {

    private static final Logger LOG = LoggerFactory.getLogger(CineeLauncher.class);

    private CineeLauncher() {
    }

    public static void main(String[] args) {
        String mode = "launcher";
        int port = Integer.parseInt(System.getProperty("cinee.port",
                System.getenv().getOrDefault("CINEE_PORT", "8080")));

        for (String arg : args) {
            if (arg.startsWith("--mode=")) {
                mode = arg.substring("--mode=".length()).trim().toLowerCase();
            } else if (arg.startsWith("--port=")) {
                port = Integer.parseInt(arg.substring("--port=".length()).trim());
            }
        }

        WebServer webServer = new WebServer(port);
        MaintenanceScheduler scheduler = new MaintenanceScheduler(webServer::cleanupSessions);
        scheduler.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            webServer.stop();
            scheduler.stop();
            LOG.info("Plataforma Cinee detenida ordenadamente.");
        }));

        switch (mode) {
            case "web" -> startWebOnly(webServer);
            case "client" -> {
                setLookAndFeel();
                SwingUtilities.invokeLater(() -> new LlamaCinemaFrame().setVisible(true));
            }
            case "admin" -> {
                setLookAndFeel();
                SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
            }
            case "all" -> {
                startWebSafe(webServer);
                setLookAndFeel();
                SwingUtilities.invokeLater(() -> showLauncherWindow(webServer));
            }
            default -> {
                setLookAndFeel();
                SwingUtilities.invokeLater(() -> showLauncherWindow(webServer));
            }
        }
    }

    private static void startWebOnly(WebServer webServer) {
        try {
            webServer.start();
            LOG.info("Modo WEB activo en http://localhost:{}/ (presiona Ctrl+C para salir)", webServer.getPort());
        } catch (Exception ex) {
            LOG.error("No se pudo iniciar el servidor web en el puerto {}", webServer.getPort(), ex);
            System.exit(1);
        }
    }

    private static void startWebSafe(WebServer webServer) {
        try {
            webServer.start();
        } catch (Exception ex) {
            LOG.error("Error al iniciar servidor web embebido", ex);
        }
    }

    private static void setLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
    }

    private static void showLauncherWindow(WebServer webServer) {
        JFrame frame = new JFrame("LLAMA Panel · Plataforma Multiplataforma");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(620, 460);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(Ui.BG);
        frame.setLayout(new BorderLayout(0, 16));

        JPanel header = new JPanel();
        header.setBackground(Ui.SIDEBAR);
        header.setBorder(new EmptyBorder(22, 26, 20, 26));
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(Ui.label("LLAMA PANEL", 24, true, Ui.TEXT));
        header.add(Box.createVerticalStrut(4));
        header.add(Ui.label("Java Desktop + Servidor Web Embebido · JVM única optimizada en RAM", 12, false, Ui.MUTED));
        frame.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(2, 2, 14, 14));
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(8, 26, 8, 26));

        JButton btnClient = Ui.button("Llama Cine (Desktop)", Ui.RED);
        btnClient.setPreferredSize(new Dimension(240, 80));
        btnClient.addActionListener(e -> new LlamaCinemaFrame().setVisible(true));

        JButton btnAdmin = Ui.button("Panel Admin (Desktop)", new Color(35, 47, 69));
        btnAdmin.addActionListener(e -> {
            LoginFrame login = new LoginFrame();
            login.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            login.setVisible(true);
        });

        JButton btnWeb = Ui.button("Abrir Plataforma Web", new Color(26, 115, 62));
        btnWeb.addActionListener(e -> {
            try {
                if (!webServer.isRunning()) {
                    webServer.start();
                }
                URI uri = URI.create("http://localhost:" + webServer.getPort());
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().browse(uri);
                } else {
                    JOptionPane.showMessageDialog(frame, "Servidor activo en: " + uri);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Error al iniciar Web: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton btnHealth = Ui.button("Configurar BD y Salud", new Color(88, 60, 128));
        btnHealth.addActionListener(e -> {
            MonitoringService mon = MonitoringService.getInstance();
            var mem = mon.getMemorySnapshot();
            String msg = String.format(
                    "Estado BD MySQL: %s%nMemoria Heap JVM: %d MB / %d MB (%.1f%%)%nUptime: %d s%nServidor Web: %s%n%n¿Deseas abrir la configuración de conexión MySQL?",
                    mon.isDatabaseHealthy() ? "CONECTADA (UP)" : "NO CONECTADA (DOWN)",
                    mem.usedMb(), mem.maxMb(), mem.usagePercent(),
                    mon.getUptimeSeconds(),
                    webServer.isRunning() ? "Activo en puerto " + webServer.getPort() : "En espera");
            int opt = JOptionPane.showConfirmDialog(frame, msg, "Monitoreo y Base de Datos", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
            if (opt == JOptionPane.YES_OPTION) {
                new ConnectionDialog(frame).setVisible(true);
            }
        });

        center.add(btnClient);
        center.add(btnAdmin);
        center.add(btnWeb);
        center.add(btnHealth);
        frame.add(center, BorderLayout.CENTER);

        JLabel footerStatus = Ui.label("Calculando estado del sistema...", 11, false, Ui.MUTED);
        footerStatus.setBorder(new EmptyBorder(10, 26, 16, 26));
        frame.add(footerStatus, BorderLayout.SOUTH);

        Timer timer = new Timer(2500, e -> {
            var mem = MonitoringService.getInstance().getMemorySnapshot();
            footerStatus.setText(String.format("Heap RAM: %d MB / %d MB (%.1f%%)  ·  Web: %s  ·  Cron Mantenimiento: ACTIVO",
                    mem.usedMb(), mem.maxMb(), mem.usagePercent(),
                    webServer.isRunning() ? "http://localhost:" + webServer.getPort() : "Detenido"));
        });
        timer.setInitialDelay(100);
        timer.start();

        frame.setVisible(true);
    }
}
