package pe.cinee.web;

import CLASES.Asiento;
import CLASES.Bebida;
import CLASES.Cliente;
import CLASES.Combo;
import CLASES.Detalle_Venta;
import CLASES.Entrada;
import CLASES.Funcion;
import CLASES.Pelicula;
import CLASES.Preventa;
import CLASES.Sala;
import CLASES.Snack;
import CLASES.Ticket;
import CLASES.Venta;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.cinee.admin.AdminRepository;
import pe.cinee.admin.model.DashboardData;
import pe.cinee.admin.model.SaleRecord;
import pe.cinee.admin.repository.SalesRepository;
import pe.cinee.dao.MySqlVentaDAO;
import pe.cinee.monitoring.MonitoringService;
import pe.cinee.service.CarteleraService;
import pe.cinee.service.ExcelExportService;
import pe.cinee.service.ValidationService;
import pe.cinee.service.VentaService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Servidor Web embebido ligero (JDK HttpServer) para la plataforma multiplataforma Cinee.
 */
public final class WebServer {

    private static final Logger LOG = LoggerFactory.getLogger(WebServer.class);
    private static final Logger SEC_LOG = LoggerFactory.getLogger("pe.cinee.security");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final int port;
    private final CarteleraService carteleraService = CarteleraService.getInstance();
    private final VentaService ventaService = new VentaService(new MySqlVentaDAO());
    private final SalesRepository salesRepository = new SalesRepository();
    private final AdminRepository adminRepository = new AdminRepository();
    private final ExcelExportService excelExportService = new ExcelExportService();
    private final Cache<String, String> adminSessions = CacheBuilder.newBuilder()
            .maximumSize(100)
            .expireAfterAccess(30, TimeUnit.MINUTES)
            .build();

    private HttpServer server;

    public WebServer(int port) {
        this.port = port;
    }

    public synchronized void start() throws IOException {
        if (server != null) return;
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        server.createContext("/health", this::handleHealth);
        server.createContext("/metrics", this::handleMetrics);
        server.createContext("/api/movies", this::handleMovies);
        server.createContext("/api/snacks", this::handleSnacks);
        server.createContext("/api/pricing", this::handlePricing);
        server.createContext("/api/seats", this::handleSeats);
        server.createContext("/api/sales", this::handleCreateSale);
        server.createContext("/api/admin/login", this::handleAdminLogin);
        server.createContext("/api/admin/dashboard", this::handleAdminDashboard);
        server.createContext("/api/admin/sales", this::handleAdminSales);
        server.createContext("/api/admin/sales/detail", this::handleAdminSaleDetail);
        server.createContext("/api/admin/sales/delete", this::handleAdminDeleteSale);
        server.createContext("/api/admin/upload", this::handleAdminUpload);
        server.createContext("/api/admin/movies", this::handleAdminMovies);
        server.createContext("/api/admin/movies/move", this::handleAdminMoveMovie);
        server.createContext("/api/admin/movies/delete", this::handleAdminDeleteMovie);
        server.createContext("/api/admin/movies/reset", this::handleAdminResetMovies);
        server.createContext("/api/admin/snacks", this::handleAdminSnacks);
        server.createContext("/api/admin/snacks/delete", this::handleAdminDeleteSnack);
        server.createContext("/api/admin/snacks/reset", this::handleAdminResetSnacks);
        server.createContext("/api/admin/pricing", this::handleAdminPricing);
        server.createContext("/api/admin/export/xlsx", this::handleAdminExportExcel);
        server.createContext("/uploads/", this::handleUploads);
        server.createContext("/imagenes/", this::handleImages);
        server.createContext("/", this::handleStatic);

        server.start();
        LOG.info("Servidor Web multiplataforma Cinee iniciado en http://localhost:{}", port);
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(1);
            server = null;
            LOG.info("Servidor Web detenido.");
        }
    }

    public boolean isRunning() {
        return server != null;
    }

    public int getPort() {
        return port;
    }

    public void cleanupSessions() {
        adminSessions.cleanUp();
    }

    private void handleHealth(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        sendJson(ex, 200, MonitoringService.getInstance().toHealthJson());
        MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, false);
    }

    private void handleMetrics(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        sendJson(ex, 200, MonitoringService.getInstance().toMetricsJson(carteleraService.cacheHitRate()));
        MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, false);
    }

    private void handleMovies(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        try {
            StringBuilder sb = new StringBuilder("{");
            sb.append("\"disponibles\":").append(moviesToJson(carteleraService.getDisponibles(), false)).append(',');
            sb.append("\"proximamente\":").append(moviesToJson(carteleraService.getProximamente(), true));
            sb.append('}');
            sendJson(ex, 200, sb.toString());
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, false);
        } catch (Exception e) {
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, true);
            sendJson(ex, 500, "{\"error\":\"Error interno al obtener cartelera\"}");
        }
    }

    private String moviesToJson(List<Pelicula> list, boolean proximamente) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Pelicula p = list.get(i);
            if (i > 0) sb.append(',');
            sb.append('{')
              .append("\"id\":").append(p.getId()).append(',')
              .append("\"titulo\":").append(jsonStr(p.getTitulo())).append(',')
              .append("\"sinopsis\":").append(jsonStr(p.getSinopsis())).append(',')
              .append("\"duracion\":").append(jsonStr(p.getDuracion())).append(',')
              .append("\"clasificacion\":").append(jsonStr(p.getClasificacion())).append(',')
              .append("\"imagen\":").append(jsonStr(p.getRutaImagen())).append(',')
              .append("\"proximamente\":").append(proximamente).append(',')
              .append("\"horarios\":").append(horariosToJson(p.getHorariosPorDia()))
              .append('}');
        }
        sb.append(']');
        return sb.toString();
    }

    private void handleSeats(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        try {
            Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
            int movieId = Integer.parseInt(q.getOrDefault("movieId", "1"));
            String date = q.getOrDefault("date", "HOY");
            String time = q.getOrDefault("time", "");
            String room = q.getOrDefault("room", "SALA-" + ((movieId - 1) % 3 + 1));

            Set<String> occupied = ventaService.consultarAsientosOcupados(movieId, date, time, room);
            StringBuilder sb = new StringBuilder("{\"occupied\":[");
            int idx = 0;
            for (String s : occupied) {
                if (idx++ > 0) sb.append(',');
                sb.append(jsonStr(s));
            }
            sb.append("]}");
            sendJson(ex, 200, sb.toString());
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, false);
        } catch (Exception e) {
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, true);
            sendJson(ex, 200, "{\"occupied\":[],\"warning\":\"BD no disponible\"}");
        }
    }

    private void handleCreateSale(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Método no permitido\"}");
            return;
        }
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> data = parseSimpleJson(body);

            int movieId = Integer.parseInt(data.getOrDefault("movieId", "1"));
            Pelicula movie = carteleraService.findById(movieId)
                    .orElseThrow(() -> new IllegalArgumentException("Película no encontrada"));

            String tipoDoc = ValidationService.sanitizeText(data.getOrDefault("tipoDocumento", "DNI"));
            String doc = ValidationService.sanitizeText(data.getOrDefault("documento", ""));
            String nombre = ValidationService.sanitizeText(data.getOrDefault("nombre", ""));
            String email = ValidationService.sanitizeText(data.getOrDefault("email", ""));
            String telefono = ValidationService.sanitizeText(data.getOrDefault("telefono", ""));
            String fecha = ValidationService.sanitizeText(data.getOrDefault("fecha", "HOY"));
            String hora = ValidationService.sanitizeText(data.getOrDefault("hora", "02:10 PM"));
            String metodoPago = ValidationService.sanitizeText(data.getOrDefault("metodoPago", "Yape"));
            String seatsCsv = data.getOrDefault("asientos", "");

            if (StringUtils.isBlank(nombre) || !ValidationService.isValidDocument(tipoDoc, doc)
                    || !ValidationService.isValidEmail(email) || !ValidationService.isValidPhone(telefono)) {
                sendJson(ex, 400, "{\"error\":\"Datos inválidos. Verifica documento, correo (usuario@dominio.com) y teléfono de 9 dígitos.\"}");
                return;
            }

            List<Asiento> asientos = new ArrayList<>();
            for (String code : seatsCsv.split(",")) {
                String c = code.trim().toUpperCase();
                if (!c.isEmpty()) {
                    if (!ValidationService.isValidSeatCode(c)) {
                        sendJson(ex, 400, "{\"error\":\"Código de asiento inválido: " + c + "\"}");
                        return;
                    }
                    asientos.add(new Asiento(c, c, "Ocupado"));
                }
            }
            if (asientos.isEmpty()) {
                sendJson(ex, 400, "{\"error\":\"Debe seleccionar al menos un asiento.\"}");
                return;
            }

            int cantAdulto = parseNonNegInt(data.get("adultos"), asientos.size());
            int cantNino = parseNonNegInt(data.get("ninos"), 0);
            int cantMayor = parseNonNegInt(data.get("mayores"), 0);
            if (cantAdulto + cantNino + cantMayor != asientos.size()) {
                cantAdulto = asientos.size();
                cantNino = 0;
                cantMayor = 0;
            }

            int roomNum = ((movieId - 1) % 3) + 1;
            Sala sala = new Sala("SALA-" + roomNum, roomNum, 60);
            Funcion funcion = new Funcion("FUN-" + movieId + "-" + System.currentTimeMillis(), fecha, hora, movie, sala);
            Preventa preventa = new Preventa();
            preventa.setFuncion(funcion);
            for (Asiento a : asientos) preventa.agregarAsiento(a);

            String ventaId = "WEB-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + (1000 + RANDOM.nextInt(9000));
            String ticketId = "TKT-" + ventaId;
            String qrCode = "QR-" + ventaId;

            int dayIdx = parseNonNegInt(data.get("dayIdx"), 0);
            int descPct = carteleraService.getDescuentoParaDia(dayIdx);
            double factor = (100.0 - descPct) / 100.0;

            Venta venta = new Venta(ventaId, preventa);
            int detIdx = 1;
            if (cantAdulto > 0) {
                double pA = Math.round(carteleraService.getPrecioAdulto() * factor * 100.0) / 100.0;
                venta.agregarDetalle(new Detalle_Venta("DET-" + detIdx++,
                        new Entrada("ENT-ADU", "Entrada Adulto", pA, "Adulto"), cantAdulto));
            }
            if (cantNino > 0) {
                double pN = Math.round(carteleraService.getPrecioNino() * factor * 100.0) / 100.0;
                venta.agregarDetalle(new Detalle_Venta("DET-" + detIdx++,
                        new Entrada("ENT-NIN", "Entrada Niño", pN, "Niño"), cantNino));
            }
            if (cantMayor > 0) {
                double pM = Math.round(carteleraService.getPrecioMayor() * factor * 100.0) / 100.0;
                venta.agregarDetalle(new Detalle_Venta("DET-" + detIdx++,
                        new Entrada("ENT-MAY", "Entrada Adulto Mayor", pM, "Adulto Mayor"), cantMayor));
            }

            // Dulcería opcional: formato "COMBO1:1,PAL_MED:2"
            String snacksCsv = data.getOrDefault("snacks", "");
            if (!snacksCsv.isBlank()) {
                for (String item : snacksCsv.split(",")) {
                    String[] parts = item.split(":");
                    if (parts.length == 2) {
                        String code = parts[0].trim();
                        int qty = parseNonNegInt(parts[1].trim(), 0);
                        if (qty > 0) {
                            CLASES.Producto prod = carteleraService.toDomainProduct(code);
                            if (prod != null) {
                                venta.agregarDetalle(new Detalle_Venta("DET-" + detIdx++, prod, qty));
                            }
                        }
                    }
                }
            }

            double total = venta.getTotal();
            Cliente cliente = new Cliente(doc, nombre, email, telefono);
            preventa.setCliente(cliente);
            Ticket ticket = new Ticket(ticketId, qrCode, venta);

            ventaService.registrarVenta(venta, cliente, tipoDoc, metodoPago, ticket);
            MonitoringService.getInstance().recordSale();
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, false);

            sendJson(ex, 201, String.format(java.util.Locale.US,
                    "{\"ok\":true,\"ventaId\":%s,\"ticketId\":%s,\"qrCode\":%s,\"total\":%.2f}",
                    jsonStr(ventaId), jsonStr(ticketId), jsonStr(qrCode), total));
        } catch (IllegalArgumentException | IllegalStateException exValidation) {
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, true);
            sendJson(ex, 400, "{\"error\":" + jsonStr(exValidation.getMessage()) + "}");
        } catch (Exception e) {
            LOG.error("Error al registrar venta Web", e);
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, true);
            sendJson(ex, 500, "{\"error\":" + jsonStr("No se pudo procesar la venta: " + e.getMessage()) + "}");
        }
    }

    private void handleSnacks(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        var list = carteleraService.getSnacks();
        for (int i = 0; i < list.size(); i++) {
            var s = list.get(i);
            if (i > 0) sb.append(',');
            sb.append(String.format(java.util.Locale.US,
                    "{\"code\":%s,\"cat\":%s,\"name\":%s,\"price\":%.2f,\"img\":%s}",
                    jsonStr(s.code()), jsonStr(s.cat()), jsonStr(s.name()), s.price(), jsonStr(s.img())));
        }
        sb.append(']');
        sendJson(ex, 200, sb.toString());
    }

    private void handlePricing(HttpExchange ex) throws IOException {
        sendJson(ex, 200, String.format(java.util.Locale.US,
                "{\"adulto\":%.2f,\"nino\":%.2f,\"mayor\":%.2f,\"d0\":%d,\"d1\":%d,\"d2\":%d}",
                carteleraService.getPrecioAdulto(), carteleraService.getPrecioNino(),
                carteleraService.getPrecioMayor(), carteleraService.getDescuentoParaDia(0),
                carteleraService.getDescuentoParaDia(1), carteleraService.getDescuentoParaDia(2)));
    }

    private static int parseNonNegInt(String raw, int fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Math.max(0, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void handleAdminLogin(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Método no permitido\"}");
            return;
        }
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> data = parseSimpleJson(body);
            String user = ValidationService.sanitizeText(data.getOrDefault("username", ""));
            String pass = data.getOrDefault("password", "");
            if (StringUtils.isAnyBlank(user, pass)) {
                sendJson(ex, 400, "{\"error\":\"Usuario y contraseña requeridos.\"}");
                return;
            }
            boolean ok = adminRepository.authenticate(user, pass.toCharArray());
            if (!ok) {
                SEC_LOG.warn("Intento de acceso Web fallido para usuario '{}'", user);
                MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, true);
                sendJson(ex, 401, "{\"error\":\"Credenciales inválidas.\"}");
                return;
            }
            byte[] tokenBytes = new byte[24];
            RANDOM.nextBytes(tokenBytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
            adminSessions.put(token, user);
            SEC_LOG.info("Sesión Web Admin iniciada para usuario '{}'", user);
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, false);
            sendJson(ex, 200, "{\"token\":" + jsonStr(token) + ",\"user\":" + jsonStr(user) + "}");
        } catch (Exception e) {
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, true);
            sendJson(ex, 500, "{\"error\":" + jsonStr(e.getMessage()) + "}");
        }
    }

    private void handleAdminMovies(HttpExchange ex) throws IOException {
        String user = requireAdminAuth(ex);
        if (user == null) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Método no permitido\"}");
            return;
        }
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> data = parseSimpleJson(body);
            Integer id = data.containsKey("id") && !data.get("id").isBlank() ? Integer.parseInt(data.get("id")) : null;
            String titulo = ValidationService.sanitizeText(data.getOrDefault("titulo", ""));
            String sinopsis = ValidationService.sanitizeText(data.getOrDefault("sinopsis", "Estreno exclusivo en Llama Cine."));
            String duracion = ValidationService.sanitizeText(data.getOrDefault("duracion", "1 hr 45 min"));
            String clasificacion = ValidationService.sanitizeText(data.getOrDefault("clasificacion", "| +14 | APT"));
            String imagen = data.getOrDefault("imagen", "/imagenes/cartelera/Scream7.jpg");
            boolean prox = "true".equalsIgnoreCase(data.getOrDefault("proximamente", "false"));
            String h1 = ValidationService.sanitizeText(data.getOrDefault("horarios", "04:00 PM,07:00 PM,09:30 PM"));
            if (StringUtils.isBlank(titulo)) {
                sendJson(ex, 400, "{\"error\":\"El título es obligatorio.\"}");
                return;
            }
            String[] slots = h1.split(",");
            for (int i = 0; i < slots.length; i++) slots[i] = slots[i].trim();
            Pelicula p = carteleraService.saveOrUpdateMovie(id, titulo, sinopsis, duracion, clasificacion, imagen,
                    new String[][]{slots, slots, slots}, prox);
            sendJson(ex, 201, "{\"ok\":true,\"id\":" + p.getId() + ",\"titulo\":" + jsonStr(p.getTitulo()) + "}");
        } catch (Exception e) {
            sendJson(ex, 500, "{\"error\":" + jsonStr(e.getMessage()) + "}");
        }
    }

    private void handleAdminMoveMovie(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> data = parseSimpleJson(body);
        int id = parseNonNegInt(data.get("id"), 0);
        boolean toProx = "true".equalsIgnoreCase(data.getOrDefault("toProximamente", "false"));
        boolean ok = carteleraService.moveMovie(id, toProx);
        sendJson(ex, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"error\":\"Película no encontrada\"}");
    }

    private void handleAdminDeleteMovie(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> data = parseSimpleJson(body);
        int id = parseNonNegInt(data.get("id"), 0);
        boolean ok = carteleraService.deleteMovie(id);
        sendJson(ex, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"error\":\"Película no encontrada\"}");
    }

    private void handleAdminResetMovies(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        carteleraService.resetMovies();
        sendJson(ex, 200, "{\"ok\":true}");
    }

    private void handleAdminSnacks(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> data = parseSimpleJson(body);
        String code = ValidationService.sanitizeText(data.getOrDefault("code", "SNK-" + System.currentTimeMillis() % 1000));
        String cat = ValidationService.sanitizeText(data.getOrDefault("cat", "COMBOS"));
        String name = ValidationService.sanitizeText(data.getOrDefault("name", ""));
        double price = Double.parseDouble(data.getOrDefault("price", "15.0"));
        String img = data.getOrDefault("img", "/imagenes/comida/Combo1.png");
        if (StringUtils.isBlank(name) || price <= 0) {
            sendJson(ex, 400, "{\"error\":\"Nombre y precio positivo requeridos.\"}");
            return;
        }
        carteleraService.saveOrUpdateSnack(code, cat, name, price, img);
        sendJson(ex, 200, "{\"ok\":true}");
    }

    private void handleAdminDeleteSnack(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> data = parseSimpleJson(body);
        boolean ok = carteleraService.deleteSnack(data.getOrDefault("code", ""));
        sendJson(ex, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"error\":\"Producto no encontrado\"}");
    }

    private void handleAdminResetSnacks(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        carteleraService.resetSnacks();
        sendJson(ex, 200, "{\"ok\":true}");
    }

    private void handleAdminPricing(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> data = parseSimpleJson(body);
        double a = Double.parseDouble(data.getOrDefault("adulto", "22"));
        double n = Double.parseDouble(data.getOrDefault("nino", "13"));
        double m = Double.parseDouble(data.getOrDefault("mayor", "16"));
        int d0 = parseNonNegInt(data.get("d0"), 0);
        int d1 = parseNonNegInt(data.get("d1"), 0);
        int d2 = parseNonNegInt(data.get("d2"), 0);
        carteleraService.updatePricing(a, n, m, d0, d1, d2);
        sendJson(ex, 200, "{\"ok\":true}");
    }

    private void handleAdminDashboard(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        String user = requireAdminAuth(ex);
        if (user == null) return;
        try {
            DashboardData d = salesRepository.getDashboard(null, null);
            StringBuilder moviesJson = new StringBuilder("[");
            for (int i = 0; i < d.topMovies().size(); i++) {
                var m = d.topMovies().get(i);
                if (i > 0) moviesJson.append(',');
                moviesJson.append(String.format(java.util.Locale.US,
                        "{\"name\":%s,\"value\":%.2f,\"count\":%d}", jsonStr(m.name()), m.value(), m.count()));
            }
            moviesJson.append(']');

            StringBuilder payJson = new StringBuilder("[");
            for (int i = 0; i < d.paymentTotals().size(); i++) {
                var p = d.paymentTotals().get(i);
                if (i > 0) payJson.append(',');
                payJson.append(String.format(java.util.Locale.US,
                        "{\"name\":%s,\"value\":%.2f,\"count\":%d}", jsonStr(p.name()), p.value(), p.count()));
            }
            payJson.append(']');

            String json = String.format(java.util.Locale.US,
                    "{\"salesCount\":%d,\"totalRevenue\":%.2f,\"averageTicket\":%.2f,\"uniqueCustomers\":%d,\"topMovies\":%s,\"paymentTotals\":%s}",
                    d.saleCount(), d.revenue(), d.averageSale(), d.customerCount(), moviesJson, payJson);
            sendJson(ex, 200, json);
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, false);
        } catch (Exception e) {
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, true);
            sendJson(ex, 500, "{\"error\":" + jsonStr(e.getMessage()) + "}");
        }
    }

    private void handleAdminSales(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        String user = requireAdminAuth(ex);
        if (user == null) return;
        try {
            Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
            String search = q.getOrDefault("q", "");
            List<SaleRecord> list = salesRepository.getSales(null, null, search);
            StringBuilder sb = new StringBuilder("[");
            int limit = Math.min(list.size(), 100);
            for (int i = 0; i < limit; i++) {
                SaleRecord s = list.get(i);
                if (i > 0) sb.append(',');
                sb.append('{')
                  .append("\"id\":").append(jsonStr(s.id())).append(',')
                  .append("\"date\":").append(jsonStr(s.date() == null ? "" : s.date().toString())).append(',')
                  .append("\"customer\":").append(jsonStr(s.customer())).append(',')
                  .append("\"movie\":").append(jsonStr(s.movie())).append(',')
                  .append("\"seats\":").append(jsonStr(s.seats())).append(',')
                  .append("\"payment\":").append(jsonStr(s.payment())).append(',')
                  .append("\"total\":").append(s.total()).append(',')
                  .append("\"state\":").append(jsonStr(s.state()))
                  .append('}');
            }
            sb.append(']');
            sendJson(ex, 200, sb.toString());
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, false);
        } catch (Exception e) {
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, true);
            sendJson(ex, 500, "{\"error\":" + jsonStr(e.getMessage()) + "}");
        }
    }

    private void handleAdminExportExcel(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        String user = requireAdminAuth(ex);
        if (user == null) return;
        try {
            List<SaleRecord> list = salesRepository.getSales(null, null, "");
            byte[] xlsx = excelExportService.exportSalesToBytes(list);
            ex.getResponseHeaders().set("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            ex.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"reporte_ventas_cinee.xlsx\"");
            ex.sendResponseHeaders(200, xlsx.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(xlsx);
            }
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, false);
        } catch (Exception e) {
            MonitoringService.getInstance().recordRequest(System.currentTimeMillis() - t0, true);
            sendJson(ex, 500, "{\"error\":" + jsonStr(e.getMessage()) + "}");
        }
    }

    private String requireAdminAuth(HttpExchange ex) throws IOException {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7).trim();
            String user = adminSessions.getIfPresent(token);
            if (user != null) return user;
        }
        sendJson(ex, 401, "{\"error\":\"No autorizado. Inicia sesión como administrador.\"}");
        return null;
    }

    private void handleAdminSaleDetail(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        try {
            Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
            String id = q.getOrDefault("id", "");
            var d = salesRepository.getSaleDetail(id);
            if (d == null) {
                sendJson(ex, 404, "{\"error\":\"Venta no encontrada\"}");
                return;
            }
            var s = d.sale();
            StringBuilder items = new StringBuilder("[");
            for (int i = 0; i < d.lines().size(); i++) {
                var l = d.lines().get(i);
                if (i > 0) items.append(',');
                items.append(String.format(java.util.Locale.US,
                        "{\"name\":%s,\"cat\":%s,\"qty\":%d,\"unit\":%.2f,\"sub\":%.2f}",
                        jsonStr(l.productName()), jsonStr(l.category()), l.quantity(), l.unitPrice(), l.subtotal()));
            }
            items.append(']');
            String json = String.format(java.util.Locale.US,
                    "{\"id\":%s,\"date\":%s,\"customer\":%s,\"doc\":%s,\"email\":%s,\"phone\":%s,\"movie\":%s,\"fnDate\":%s,\"fnTime\":%s,\"room\":%s,\"seats\":%s,\"payment\":%s,\"ticket\":%s,\"qr\":%s,\"total\":%.2f,\"lines\":%s}",
                    jsonStr(s.id()), jsonStr(s.date() == null ? "" : s.date().toString()),
                    jsonStr(s.customer()), jsonStr(s.document()), jsonStr(s.email()), jsonStr(s.phone()),
                    jsonStr(s.movie()), jsonStr(s.functionDate()), jsonStr(s.functionTime()),
                    jsonStr(s.roomCode()), jsonStr(s.seats()), jsonStr(s.payment()),
                    jsonStr(s.ticketCode()), jsonStr(s.qrCode()), s.total(), items);
            sendJson(ex, 200, json);
        } catch (Exception e) {
            sendJson(ex, 500, "{\"error\":" + jsonStr(e.getMessage()) + "}");
        }
    }

    private void handleAdminDeleteSale(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> data = parseSimpleJson(body);
            boolean ok = salesRepository.deleteSale(data.getOrDefault("id", ""));
            sendJson(ex, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"error\":\"Venta no encontrada\"}");
        } catch (Exception e) {
            sendJson(ex, 500, "{\"error\":" + jsonStr(e.getMessage()) + "}");
        }
    }

    private void handleAdminUpload(HttpExchange ex) throws IOException {
        if (requireAdminAuth(ex) == null) return;
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> data = parseSimpleJson(body);
            String ext = data.getOrDefault("ext", "png").replaceAll("[^A-Za-z0-9]", "");
            if (ext.isEmpty()) ext = "png";
            String b64 = data.getOrDefault("data", "");
            int comma = b64.indexOf(',');
            if (comma >= 0) b64 = b64.substring(comma + 1);
            byte[] bytes = Base64.getDecoder().decode(b64);
            java.nio.file.Path dir = java.nio.file.Paths.get("uploads");
            java.nio.file.Files.createDirectories(dir);
            String fname = "img_" + System.currentTimeMillis() + "." + ext;
            java.nio.file.Files.write(dir.resolve(fname), bytes);
            sendJson(ex, 200, "{\"url\":\"/uploads/" + fname + "\"}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"error\":\"No se pudo guardar la imagen: " + e.getMessage() + "\"}");
        }
    }

    private void handleUploads(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.contains("..")) { sendText(ex, 403, "Forbidden", "text/plain"); return; }
        String fname = path.substring("/uploads/".length());
        java.nio.file.Path file = java.nio.file.Paths.get("uploads", fname);
        if (!java.nio.file.Files.exists(file)) { sendText(ex, 404, "Not Found", "text/plain"); return; }
        byte[] bytes = java.nio.file.Files.readAllBytes(file);
        String ct = fname.endsWith(".jpg") || fname.endsWith(".jpeg") ? "image/jpeg" : "image/png";
        ex.getResponseHeaders().set("Content-Type", ct);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    private void handleImages(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.contains("..")) {
            sendText(ex, 403, "Forbidden", "text/plain");
            return;
        }
        String decoded = URLDecoder.decode(path, StandardCharsets.UTF_8);
        try (InputStream is = WebServer.class.getResourceAsStream(decoded)) {
            if (is == null) {
                sendText(ex, 404, "Not Found", "text/plain");
                return;
            }
            byte[] bytes = is.readAllBytes();
            String ct = decoded.endsWith(".png") ? "image/png" : "image/jpeg";
            ex.getResponseHeaders().set("Content-Type", ct);
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if ("/".equals(path)) path = "/index.html";
        if (path.contains("..")) {
            sendText(ex, 403, "Forbidden", "text/plain");
            return;
        }
        try (InputStream is = WebServer.class.getResourceAsStream("/web" + path)) {
            if (is == null) {
                sendText(ex, 404, "Recurso no encontrado", "text/plain");
                return;
            }
            byte[] bytes = is.readAllBytes();
            String ct = path.endsWith(".css") ? "text/css; charset=UTF-8"
                    : path.endsWith(".js") ? "application/javascript; charset=UTF-8"
                    : "text/html; charset=UTF-8";
            ex.getResponseHeaders().set("Content-Type", ct);
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendText(HttpExchange ex, int status, String text, String contentType) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isBlank()) return map;
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static Map<String, String> parseSimpleJson(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null) return map;
        String trimmed = json.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            trimmed = trimmed.substring(1, trimmed.length() - 1);
        }
        boolean inQuotes = false;
        StringBuilder current = new StringBuilder();
        List<String> pairs = new ArrayList<>();
        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
            if (ch == '"' && (i == 0 || trimmed.charAt(i - 1) != '\\')) inQuotes = !inQuotes;
            if (ch == ',' && !inQuotes) {
                pairs.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        if (current.length() > 0) pairs.add(current.toString());
        for (String p : pairs) {
            int colon = p.indexOf(':');
            if (colon > 0) {
                String k = unquote(p.substring(0, colon).trim());
                String v = unquote(p.substring(colon + 1).trim());
                map.put(k, v);
            }
        }
        return map;
    }

    private static String unquote(String s) {
        if (s.startsWith("\"") && s.endsWith("\"") && s.length() >= 2) {
            return s.substring(1, s.length() - 1).replace("\\\"", "\"");
        }
        return s;
    }

    private static String jsonStr(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "") + "\"";
    }

    private static String horariosToJson(String[][] h) {
        if (h == null) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < h.length; i++) {
            if (i > 0) sb.append(',');
            sb.append('[');
            for (int j = 0; j < h[i].length; j++) {
                if (j > 0) sb.append(',');
                sb.append(jsonStr(h[i][j]));
            }
            sb.append(']');
        }
        sb.append(']');
        return sb.toString();
    }
}
