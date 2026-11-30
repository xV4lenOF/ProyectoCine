package pe.cinee.maintenance;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.cinee.monitoring.MonitoringService;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Planificador interno de tareas de mantenimiento (Cron Jobs en JVM).
 * Ejecuta limpieza de sesiones, verificación periódica de memoria/BD y auditoría operativa.
 */
public final class MaintenanceScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(MaintenanceScheduler.class);
    private final ScheduledExecutorService scheduler;
    private final Runnable sessionCleanupTask;
    private volatile boolean started = false;

    public MaintenanceScheduler(Runnable sessionCleanupTask) {
        this.sessionCleanupTask = sessionCleanupTask;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "cinee-maintenance-cron");
            t.setDaemon(true);
            return t;
        });
    }

    public synchronized void start() {
        if (started) return;
        started = true;

        // Cron 1: Limpieza de sesiones expiradas cada 15 minutos
        scheduler.scheduleAtFixedRate(() -> {
            try {
                if (sessionCleanupTask != null) {
                    sessionCleanupTask.run();
                }
                LOG.debug("Cron de mantenimiento: limpieza de sesiones ejecutada.");
            } catch (Exception ex) {
                LOG.error("Error en cron de limpieza de sesiones", ex);
            }
        }, 15, 15, TimeUnit.MINUTES);

        // Cron 2: Chequeo de salud y uso de RAM cada 5 minutos
        scheduler.scheduleAtFixedRate(() -> {
            try {
                MonitoringService mon = MonitoringService.getInstance();
                var mem = mon.getMemorySnapshot();
                boolean dbOk = mon.isDatabaseHealthy();
                if (mem.usagePercent() > 85.0) {
                    LOG.warn("Alerta de memoria JVM alta: {}% ({} MB / {} MB)",
                            mem.usagePercent(), mem.usedMb(), mem.maxMb());
                } else {
                    LOG.info("Chequeo periódico [Cron]: BD={}, Heap={}MB/{}MB ({}%)",
                            dbOk ? "OK" : "DOWN", mem.usedMb(), mem.maxMb(), mem.usagePercent());
                }
            } catch (Exception ex) {
                LOG.error("Error en cron de monitoreo", ex);
            }
        }, 5, 5, TimeUnit.MINUTES);

        LOG.info("MaintenanceScheduler iniciado (cron jobs de salud y limpieza activos).");
    }

    public synchronized void stop() {
        if (!started) return;
        scheduler.shutdownNow();
        started = false;
        LOG.info("MaintenanceScheduler detenido.");
    }
}
