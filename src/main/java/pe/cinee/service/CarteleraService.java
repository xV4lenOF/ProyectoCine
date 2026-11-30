package pe.cinee.service;

import CLASES.BaseDeDatos;
import CLASES.Bebida;
import CLASES.Combo;
import CLASES.Pelicula;
import CLASES.Producto;
import CLASES.Snack;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

/**
 * Servicio unificado de cartelera, dulcería y tarifas con caché en memoria (Google Guava Cache).
 */
public final class CarteleraService {

    private static final Logger LOG = LoggerFactory.getLogger(CarteleraService.class);
    private static final String KEY_DISPONIBLES = "disponibles";
    private static final String KEY_PROXIMAMENTE = "proximamente";
    private static final CarteleraService INSTANCE = new CarteleraService();

    private final List<Pelicula> initialDisponibles = List.copyOf(BaseDeDatos.peliculasDisponibles);
    private final List<Pelicula> initialProximamente = List.copyOf(BaseDeDatos.peliculasProximamente);
    private final List<SnackItem> snacks = new CopyOnWriteArrayList<>();

    private volatile double precioAdulto = 22.00;
    private volatile double precioNino = 13.00;
    private volatile double precioMayor = 16.00;
    private volatile int descuentoDia0 = 0;
    private volatile int descuentoDia1 = 0;
    private volatile int descuentoDia2 = 0;

    private final Cache<String, List<Pelicula>> cache;

    public CarteleraService() {
        this.cache = CacheBuilder.newBuilder()
                .maximumSize(10)
                .expireAfterWrite(5, TimeUnit.MINUTES)
                .recordStats()
                .build();
        resetSnacks();
    }

    public static CarteleraService getInstance() {
        return INSTANCE;
    }

    public List<Pelicula> getDisponibles() {
        List<Pelicula> cached = cache.getIfPresent(KEY_DISPONIBLES);
        if (cached != null) return cached;
        List<Pelicula> list = Collections.unmodifiableList(List.copyOf(BaseDeDatos.peliculasDisponibles));
        cache.put(KEY_DISPONIBLES, list);
        return list;
    }

    public List<Pelicula> getProximamente() {
        List<Pelicula> cached = cache.getIfPresent(KEY_PROXIMAMENTE);
        if (cached != null) return cached;
        List<Pelicula> list = Collections.unmodifiableList(List.copyOf(BaseDeDatos.peliculasProximamente));
        cache.put(KEY_PROXIMAMENTE, list);
        return list;
    }

    public Optional<Pelicula> findById(int id) {
        return Optional.ofNullable(BaseDeDatos.buscarPeliculaPorId(id));
    }

    public synchronized Pelicula saveOrUpdateMovie(Integer id, String titulo, String sinopsis, String duracion,
                                                   String clasificacion, String rutaImagen,
                                                   String[][] horarios, boolean proximamente) {
        if (id != null && id > 0) {
            deleteMovie(id);
            Pelicula updated = new Pelicula(id, titulo, sinopsis, duracion, clasificacion, rutaImagen, horarios);
            if (proximamente) BaseDeDatos.peliculasProximamente.add(updated);
            else BaseDeDatos.peliculasDisponibles.add(updated);
            invalidate();
            LOG.info("Película actualizada por Admin: [{}] {}", id, titulo);
            return updated;
        }
        int nextId = 1;
        for (Pelicula p : BaseDeDatos.peliculasDisponibles) nextId = Math.max(nextId, p.getId() + 1);
        for (Pelicula p : BaseDeDatos.peliculasProximamente) nextId = Math.max(nextId, p.getId() + 1);

        Pelicula nueva = new Pelicula(nextId, titulo, sinopsis, duracion, clasificacion, rutaImagen, horarios);
        if (proximamente) BaseDeDatos.peliculasProximamente.add(nueva);
        else BaseDeDatos.peliculasDisponibles.add(nueva);
        invalidate();
        LOG.info("Nueva película agregada por Admin: [{}] {}", nextId, titulo);
        return nueva;
    }

    public synchronized boolean moveMovie(int id, boolean toProximamente) {
        Pelicula found = BaseDeDatos.buscarPeliculaPorId(id);
        if (found == null) return false;
        BaseDeDatos.peliculasDisponibles.removeIf(p -> p.getId() == id);
        BaseDeDatos.peliculasProximamente.removeIf(p -> p.getId() == id);
        if (toProximamente) BaseDeDatos.peliculasProximamente.add(found);
        else BaseDeDatos.peliculasDisponibles.add(found);
        invalidate();
        LOG.info("Película [{}] movida a {}", id, toProximamente ? "PRÓXIMAMENTE" : "CARTELERA");
        return true;
    }

    public synchronized boolean deleteMovie(int id) {
        boolean r1 = BaseDeDatos.peliculasDisponibles.removeIf(p -> p.getId() == id);
        boolean r2 = BaseDeDatos.peliculasProximamente.removeIf(p -> p.getId() == id);
        invalidate();
        return r1 || r2;
    }

    public synchronized void resetMovies() {
        BaseDeDatos.peliculasDisponibles.clear();
        BaseDeDatos.peliculasDisponibles.addAll(initialDisponibles);
        BaseDeDatos.peliculasProximamente.clear();
        BaseDeDatos.peliculasProximamente.addAll(initialProximamente);
        invalidate();
        LOG.info("Catálogo de películas restablecido a valores originales.");
    }

    public List<SnackItem> getSnacks() {
        return Collections.unmodifiableList(new ArrayList<>(snacks));
    }

    public synchronized void saveOrUpdateSnack(String code, String cat, String name, double price, String img) {
        snacks.removeIf(s -> s.code().equalsIgnoreCase(code));
        snacks.add(new SnackItem(code.toUpperCase(), cat.toUpperCase(), name, price, img));
        LOG.info("Producto dulcería guardado: {} - {} (S/ {})", code, name, price);
    }

    public synchronized boolean deleteSnack(String code) {
        return snacks.removeIf(s -> s.code().equalsIgnoreCase(code));
    }

    public synchronized void resetSnacks() {
        snacks.clear();
        snacks.add(new SnackItem("PAL_CHI", "PALOMITAS", "Palomitas Chicas", 10.00, "/imagenes/comida/palomitaschicas.png"));
        snacks.add(new SnackItem("PAL_MED", "PALOMITAS", "Palomitas Medianas", 14.00, "/imagenes/comida/palomitasmedianas.png"));
        snacks.add(new SnackItem("PAL_GRA", "PALOMITAS", "Palomitas Grandes", 18.00, "/imagenes/comida/palomitasgrandes.png"));
        snacks.add(new SnackItem("NACHOS", "PALOMITAS", "Nachos con Queso", 15.00, "/imagenes/comida/nacho.png"));
        snacks.add(new SnackItem("COCA", "BEBIDAS", "Coca-Cola 500ml", 8.00, "/imagenes/comida/CocaCola.png"));
        snacks.add(new SnackItem("COMBO1", "COMBOS", "Combo Clásico (Popcorn + 2 Gaseosas)", 28.00, "/imagenes/comida/Combo1.png"));
        snacks.add(new SnackItem("COMBO2", "COMBOS", "Combo Pareja Deluxe + Nachos", 38.00, "/imagenes/comida/Combo2.png"));
    }

    public Producto toDomainProduct(String code) {
        for (SnackItem s : snacks) {
            if (s.code().equalsIgnoreCase(code)) {
                return switch (s.cat()) {
                    case "COMBOS" -> new Combo(s.code(), s.name(), s.price());
                    case "BEBIDAS" -> new Bebida(s.code(), s.name(), s.price(), 100, true, "500ml", "Bebida");
                    default -> new Snack(s.code(), s.name(), s.price(), 100, true, "Regular", "Dulcería");
                };
            }
        }
        return null;
    }

    public void updatePricing(double adulto, double nino, double mayor, int d0, int d1, int d2) {
        this.precioAdulto = Math.max(1.0, adulto);
        this.precioNino = Math.max(1.0, nino);
        this.precioMayor = Math.max(1.0, mayor);
        this.descuentoDia0 = Math.max(0, Math.min(90, d0));
        this.descuentoDia1 = Math.max(0, Math.min(90, d1));
        this.descuentoDia2 = Math.max(0, Math.min(90, d2));
        LOG.info("Tarifas actualizadas: A={}, N={}, M={}, Desc=[{}%, {}%, {}%]",
                precioAdulto, precioNino, precioMayor, descuentoDia0, descuentoDia1, descuentoDia2);
    }

    public double getPrecioAdulto() { return precioAdulto; }
    public double getPrecioNino() { return precioNino; }
    public double getPrecioMayor() { return precioMayor; }
    public int getDescuentoParaDia(int dayIdx) {
        return switch (dayIdx) {
            case 0 -> descuentoDia0;
            case 1 -> descuentoDia1;
            case 2 -> descuentoDia2;
            default -> 0;
        };
    }

    public double cacheHitRate() { return cache.stats().hitRate(); }
    public void invalidate() { cache.invalidateAll(); }

    public record SnackItem(String code, String cat, String name, double price, String img) {}
}
