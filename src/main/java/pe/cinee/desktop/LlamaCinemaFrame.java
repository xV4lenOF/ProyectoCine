package pe.cinee.desktop;

import CLASES.Asiento;
import CLASES.Cliente;
import CLASES.Detalle_Venta;
import CLASES.Entrada;
import CLASES.Funcion;
import CLASES.GeneradorPDF;
import CLASES.Pelicula;
import CLASES.Preventa;
import CLASES.Producto;
import CLASES.Sala;
import CLASES.Ticket;
import CLASES.Venta;
import pe.cinee.dao.MySqlVentaDAO;
import pe.cinee.monitoring.MonitoringService;
import pe.cinee.service.CarteleraService;
import pe.cinee.service.ValidationService;
import pe.cinee.service.VentaService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Interfaz Java Desktop moderna y animada para LLAMA CINE.
 * Replica visualmente la experiencia Web: Hero Carrusel con fondo difuminado,
 * rotación automática cada 5 segundos, tarjetas redondeadas con hover dorado,
 * stepper de compra de 5 pasos y Dulcería por categorías.
 */
public final class LlamaCinemaFrame extends JFrame {

    private static final Color BG = new Color(7, 11, 25);
    private static final Color TOPBAR = new Color(4, 7, 17);
    private static final Color CARD = new Color(22, 32, 56);
    private static final Color BORDER = new Color(38, 52, 84);
    private static final Color TEXT = new Color(248, 250, 252);
    private static final Color MUTED = new Color(148, 163, 184);
    private static final Color RED = new Color(225, 29, 72);
    private static final Color GOLD = new Color(250, 204, 21);
    private static final Color GREEN = new Color(22, 163, 74);

    private final CarteleraService catalogService = CarteleraService.getInstance();
    private final VentaService ventaService = new VentaService(new MySqlVentaDAO());

    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    private RoundedButton navCartelera;
    private RoundedButton navProximamente;
    private RoundedButton navDulceria;

    private Timer heroTimer;
    private int heroIdx = 0;

    // Estado de compra
    private Pelicula currentMovie;
    private boolean currentUpcoming;
    private int selectedDayIdx = 0;
    private String selectedDayLabel = "HOY";
    private String selectedTime = "";
    private final Set<String> selectedSeats = new LinkedHashSet<>();
    private int qtyAdulto = 0;
    private int qtyNino = 0;
    private int qtyMayor = 0;
    private final Map<String, Integer> snackCart = new LinkedHashMap<>();
    private String snackCategory = "PALOMITAS";

    public LlamaCinemaFrame() {
        super("LLAMA CINE · Experiencia Multiplataforma");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setExtendedState(MAXIMIZED_BOTH);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());

        add(buildTopbar(), BorderLayout.NORTH);
        body.setBackground(BG);
        add(body, BorderLayout.CENTER);

        showCartelera();
    }

    @Override
    public void dispose() {
        if (heroTimer != null) heroTimer.stop();
        super.dispose();
    }

    private JPanel buildTopbar() {
        JPanel top = new JPanel(new BorderLayout(20, 0));
        top.setBackground(TOPBAR);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(12, 28, 12, 28)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        JLabel logo = new JLabel(loadHdIcon("/imagenes/fondo/logo.png", 44, 44));
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(label("LLAMA", 22, true, TEXT));
        titles.add(label("CINE & DULCERÍA", 10, true, GOLD));
        brand.add(logo);
        brand.add(titles);
        top.add(brand, BorderLayout.WEST);

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 6));
        nav.setOpaque(false);
        navCartelera = pillButton("Cartelera", RED, TEXT, 999);
        navProximamente = pillButton("Próximamente", TOPBAR, MUTED, 999);
        navDulceria = pillButton("Dulcería", TOPBAR, MUTED, 999);

        navCartelera.addActionListener(e -> showCartelera());
        navProximamente.addActionListener(e -> showProximamente());
        navDulceria.addActionListener(e -> showDulceriaPublica());

        nav.add(navCartelera);
        nav.add(navProximamente);
        nav.add(navDulceria);
        top.add(nav, BorderLayout.CENTER);

        RoundedButton btnReload = pillButton("Actualizar", CARD, TEXT, 14);
        btnReload.addActionListener(e -> showCartelera());
        top.add(btnReload, BorderLayout.EAST);
        return top;
    }

    private void setActiveNav(RoundedButton active) {
        for (RoundedButton b : List.of(navCartelera, navProximamente, navDulceria)) {
            b.setBaseColor(b == active ? RED : TOPBAR);
            b.setForeground(b == active ? TEXT : MUTED);
        }
    }

    private void showCartelera() {
        setActiveNav(navCartelera);
        JPanel page = new JPanel();
        page.setBackground(BG);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBorder(new EmptyBorder(22, 48, 34, 48));

        List<Pelicula> list = catalogService.getDisponibles();
        if (!list.isEmpty()) {
            page.add(new HeroCarouselPanel(list));
            page.add(Box.createVerticalStrut(26));
        }

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setAlignmentX(LEFT_ALIGNMENT);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        head.add(label("Películas en Cartelera", 24, true, TEXT), BorderLayout.WEST);
        head.add(label("Selecciona una película para ver fechas reales, horarios, butacas y dulcería", 12, false, MUTED), BorderLayout.EAST);
        page.add(head);
        page.add(Box.createVerticalStrut(14));
        page.add(buildMoviesGrid(list, false));

        setBodyView("cartelera", wrapScroll(page));
    }

    private void showProximamente() {
        if (heroTimer != null) heroTimer.stop();
        setActiveNav(navProximamente);
        JPanel page = new JPanel();
        page.setBackground(BG);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBorder(new EmptyBorder(24, 48, 34, 48));

        JLabel h2 = label("Próximos Estrenos y Preventa", 24, true, GOLD);
        h2.setAlignmentX(LEFT_ALIGNMENT);
        page.add(h2);
        page.add(Box.createVerticalStrut(6));
        JLabel sub = label("Asegura tus entradas antes que nadie con nuestra Fila Virtual", 13, false, MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        page.add(sub);
        page.add(Box.createVerticalStrut(16));
        page.add(buildMoviesGrid(catalogService.getProximamente(), true));

        setBodyView("proximamente", wrapScroll(page));
    }

    private void showDulceriaPublica() {
        if (heroTimer != null) heroTimer.stop();
        setActiveNav(navDulceria);
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(BG);
        page.setBorder(new EmptyBorder(20, 48, 34, 48));

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        JLabel llama = new JLabel(loadHdIcon("/imagenes/fondo/llama.png", 920, 240));
        llama.setHorizontalAlignment(SwingConstants.CENTER);
        top.add(llama, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, 4, 16, 16));
        grid.setBackground(BG);

        JPanel tabs = buildSnackCategoryTabs(() -> fillPublicSnacks(grid));
        top.add(tabs, BorderLayout.SOUTH);
        page.add(top, BorderLayout.NORTH);

        fillPublicSnacks(grid);
        page.add(wrapScroll(grid), BorderLayout.CENTER);
        setBodyView("dulceria", page);
    }

    private void fillPublicSnacks(JPanel grid) {
        grid.removeAll();
        for (var s : catalogService.getSnacks()) {
            if (!s.cat().equalsIgnoreCase(snackCategory)) continue;
            RoundedCard card = new RoundedCard(CARD, BORDER, GOLD);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            JLabel img = new JLabel(loadHdIcon(s.img(), 120, 120));
            img.setAlignmentX(CENTER_ALIGNMENT);
            JLabel name = label("<html><center>" + s.name() + "</center></html>", 13, true, TEXT);
            name.setAlignmentX(CENTER_ALIGNMENT);
            JLabel price = label(String.format(Locale.US, "S/ %.2f", s.price()), 16, true, GOLD);
            price.setAlignmentX(CENTER_ALIGNMENT);
            JLabel sub = label("Disponible al comprar entradas", 11, false, MUTED);
            sub.setAlignmentX(CENTER_ALIGNMENT);
            card.add(img);
            card.add(Box.createVerticalStrut(8));
            card.add(name);
            card.add(Box.createVerticalStrut(4));
            card.add(price);
            card.add(Box.createVerticalStrut(4));
            card.add(sub);
            grid.add(card);
        }
        grid.revalidate();
        grid.repaint();
    }

    private JPanel buildSnackCategoryTabs(Runnable onSwitch) {
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tabs.setOpaque(false);
        List<RoundedButton> btns = new ArrayList<>();
        for (String cat : List.of("PALOMITAS", "BEBIDAS", "COMBOS")) {
            boolean active = cat.equalsIgnoreCase(snackCategory);
            RoundedButton b = pillButton(cat, active ? GOLD : CARD, active ? Color.BLACK : MUTED, 999);
            btns.add(b);
            b.addActionListener(e -> {
                snackCategory = cat;
                for (RoundedButton x : btns) {
                    boolean act = x.getText().equals(cat);
                    x.setBaseColor(act ? GOLD : CARD);
                    x.setForeground(act ? Color.BLACK : MUTED);
                }
                onSwitch.run();
            });
            tabs.add(b);
        }
        return tabs;
    }

    private JPanel buildMoviesGrid(List<Pelicula> list, boolean upcoming) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setAlignmentX(LEFT_ALIGNMENT);

        JPanel grid = new JPanel(new GridLayout(0, 5, 18, 18));
        grid.setBackground(BG);

        for (Pelicula p : list) {
            RoundedCard card = new RoundedCard(CARD, BORDER, GOLD, 0);
            card.setLayout(new BorderLayout(0, 0));
            card.setPreferredSize(new Dimension(220, 455));

            CoverPosterPanel poster = new CoverPosterPanel(loadRawImage(p.getRutaImagen()), 16);
            poster.setPreferredSize(new Dimension(220, 320));
            poster.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            poster.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { startBooking(p, upcoming); }
                @Override public void mouseEntered(MouseEvent e) { card.setHovered(true); }
                @Override public void mouseExited(MouseEvent e) { card.checkHoverExit(); }
            });

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setBorder(new EmptyBorder(18, 14, 14, 14));
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            JLabel t = label(p.getTitulo(), 15, true, TEXT);
            JLabel m = label(p.getDuracion() + " · " + p.getClasificacion(), 12, false, MUTED);
            RoundedButton btn = pillButton(upcoming ? "Reservar Preventa" : "Comprar Entradas", RED, TEXT, 10);
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            btn.addActionListener(e -> startBooking(p, upcoming));
            btn.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { card.setHovered(true); }
                @Override public void mouseExited(MouseEvent e) { card.checkHoverExit(); }
            });

            info.add(t);
            info.add(Box.createVerticalStrut(4));
            info.add(m);
            info.add(Box.createVerticalStrut(10));
            info.add(btn);

            card.add(poster, BorderLayout.CENTER);
            card.add(info, BorderLayout.SOUTH);
            grid.add(card);
        }
        wrap.add(grid, BorderLayout.NORTH);
        return wrap;
    }

    private JPanel buildStepper(int activeStep) {
        JPanel bar = new JPanel(new GridLayout(1, 5, 8, 0));
        bar.setOpaque(false);
        String[] names = {"1. Horario", "2. Butacas", "3. Boletos", "4. Dulcería", "5. Pago"};
        for (int i = 0; i < names.length; i++) {
            boolean act = (i + 1) == activeStep;
            JLabel step = label(names[i], 12, true, act ? TEXT : MUTED);
            step.setHorizontalAlignment(SwingConstants.CENTER);
            step.setOpaque(true);
            step.setBackground(act ? RED : CARD);
            step.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(act ? RED : BORDER, 1, true),
                    new EmptyBorder(8, 4, 8, 4)));
            bar.add(step);
        }
        return bar;
    }

    private void startBooking(Pelicula p, boolean upcoming) {
        if (heroTimer != null) heroTimer.stop();
        this.currentMovie = p;
        this.currentUpcoming = upcoming;
        this.selectedDayIdx = 0;
        this.selectedSeats.clear();
        this.qtyAdulto = 0;
        this.qtyNino = 0;
        this.qtyMayor = 0;
        this.snackCart.clear();

        if (upcoming) showVirtualQueueThenSchedule();
        else showStepSchedule();
    }

    private void showVirtualQueueThenSchedule() {
        JPanel qPanel = new JPanel(new GridBagLayout());
        qPanel.setBackground(BG);
        RoundedCard box = new RoundedCard(CARD, BORDER, GOLD);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setPreferredSize(new Dimension(460, 220));
        JLabel t = label("Fila Virtual de Preventa", 22, true, GOLD);
        t.setAlignmentX(CENTER_ALIGNMENT);
        JLabel s = label("Conectando con sala exclusiva de estreno...", 13, false, MUTED);
        s.setAlignmentX(CENTER_ALIGNMENT);
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setForeground(GOLD);
        bar.setStringPainted(true);
        box.add(Box.createVerticalGlue());
        box.add(t);
        box.add(Box.createVerticalStrut(10));
        box.add(s);
        box.add(Box.createVerticalStrut(18));
        box.add(bar);
        box.add(Box.createVerticalGlue());
        qPanel.add(box);
        setBodyView("queue", qPanel);

        Timer timer = new Timer(22, null);
        timer.addActionListener(e -> {
            int v = bar.getValue() + 4;
            bar.setValue(Math.min(100, v));
            if (v >= 100) {
                timer.stop();
                showStepSchedule();
            }
        });
        timer.start();
    }

    private void showStepSchedule() {
        JPanel root = new JPanel(new BorderLayout(20, 16));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(20, 48, 24, 48));

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(label(currentMovie.getTitulo(), 22, true, TEXT), BorderLayout.WEST);
        RoundedButton back = pillButton("← Volver a Cartelera", CARD, TEXT, 10);
        back.addActionListener(e -> { if (currentUpcoming) showProximamente(); else showCartelera(); });
        header.add(back, BorderLayout.EAST);
        top.add(header, BorderLayout.NORTH);
        top.add(buildStepper(1), BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);

        RoundedCard center = new RoundedCard(CARD, BORDER, BORDER);
        center.setLayout(new BorderLayout(28, 0));
        JLabel poster = new JLabel(loadHdIcon(currentMovie.getRutaImagen(), 230, 340));
        poster.setBorder(new LineBorder(GOLD, 2));
        JPanel posterWrap = new JPanel(new BorderLayout());
        posterWrap.setOpaque(false);
        posterWrap.add(poster, BorderLayout.NORTH);
        center.add(posterWrap, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.add(label(currentMovie.getTitulo(), 28, true, TEXT));
        right.add(label(currentMovie.getDuracion() + " · " + currentMovie.getClasificacion(), 13, false, MUTED));
        right.add(Box.createVerticalStrut(10));
        right.add(label("<html><div style='width:650px'>" + currentMovie.getSinopsis() + "</div></html>", 14, false, new Color(203, 213, 225)));
        right.add(Box.createVerticalStrut(18));

        JPanel timesBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        timesBox.setOpaque(false);
        timesBox.setAlignmentX(LEFT_ALIGNMENT);

        if (!currentUpcoming) {
            right.add(label("Selecciona el Día:", 13, true, GOLD));
            right.add(Box.createVerticalStrut(6));
            JPanel daysRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            daysRow.setOpaque(false);
            daysRow.setAlignmentX(LEFT_ALIGNMENT);
            List<String> days = realDays();
            selectedDayLabel = days.get(selectedDayIdx);
            List<RoundedButton> dayBtns = new ArrayList<>();
            for (int i = 0; i < days.size(); i++) {
                final int idx = i;
                int disc = catalogService.getDescuentoParaDia(idx);
                String txt = days.get(i) + (disc > 0 ? " (-" + disc + "%)" : "");
                RoundedButton db = pillButton(txt, i == selectedDayIdx ? GOLD : TOPBAR, i == selectedDayIdx ? Color.BLACK : TEXT, 10);
                dayBtns.add(db);
                db.addActionListener(e -> {
                    selectedDayIdx = idx;
                    selectedDayLabel = days.get(idx);
                    for (int j = 0; j < dayBtns.size(); j++) {
                        dayBtns.get(j).setBaseColor(j == idx ? GOLD : TOPBAR);
                        dayBtns.get(j).setForeground(j == idx ? Color.BLACK : TEXT);
                    }
                    populateTimes(timesBox);
                });
                daysRow.add(db);
            }
            right.add(daysRow);
            right.add(Box.createVerticalStrut(16));
        } else {
            selectedDayLabel = "PREVENTA";
        }

        right.add(label("Horarios Disponibles:", 13, true, GOLD));
        right.add(Box.createVerticalStrut(6));
        populateTimes(timesBox);
        right.add(timesBox);

        center.add(right, BorderLayout.CENTER);
        JPanel centerWrap = new JPanel(new BorderLayout());
        centerWrap.setOpaque(false);
        centerWrap.add(center, BorderLayout.NORTH);
        root.add(centerWrap, BorderLayout.CENTER);
        setBodyView("schedule", root);
    }

    private void populateTimes(JPanel box) {
        box.removeAll();
        String[][] all = currentMovie.getHorariosPorDia();
        List<String> slots = new ArrayList<>();
        if (all != null) {
            if (currentUpcoming) {
                for (String[] row : all) slots.addAll(List.of(row));
            } else if (selectedDayIdx < all.length) {
                slots.addAll(List.of(all[selectedDayIdx]));
            }
        }
        if (slots.isEmpty()) slots.add("04:00 PM");
        for (String t : slots) {
            RoundedButton b = pillButton(t + "  ·  Comprar", RED, TEXT, 10);
            b.addActionListener(e -> {
                selectedTime = t;
                showStepSeats();
            });
            box.add(b);
        }
        box.revalidate();
        box.repaint();
    }

    private void showStepSeats() {
        selectedSeats.clear();
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(20, 48, 24, 48));

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(label(currentMovie.getTitulo() + " · " + selectedTime, 20, true, TEXT), BorderLayout.WEST);
        RoundedButton back = pillButton("← Volver", CARD, TEXT, 10);
        back.addActionListener(e -> showStepSchedule());
        bar.add(back, BorderLayout.EAST);
        top.add(bar, BorderLayout.NORTH);
        top.add(buildStepper(2), BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);

        int roomNum = ((currentMovie.getId() - 1) % 3) + 1;
        String roomCode = "SALA 0" + roomNum;
        Set<String> occupied = Set.of();
        try {
            occupied = ventaService.consultarAsientosOcupados(currentMovie.getId(), selectedDayLabel, selectedTime, roomCode);
        } catch (Exception ignored) {
        }

        RoundedCard center = new RoundedCard(CARD, BORDER, BORDER);
        center.setLayout(new BorderLayout(0, 18));
        JLabel screen = label("P A N T A L L A   L L A M A   C I N E   (" + roomCode + ")", 13, true, TEXT);
        screen.setHorizontalAlignment(SwingConstants.CENTER);
        screen.setOpaque(true);
        screen.setBackground(new Color(51, 65, 85));
        screen.setBorder(new EmptyBorder(8, 0, 8, 0));
        center.add(screen, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(6, 10, 8, 8));
        grid.setOpaque(false);
        JLabel lblSel = label("Butacas seleccionadas: Ninguna", 14, true, GOLD);

        for (char r : new char[]{'A', 'B', 'C', 'D', 'E', 'F'}) {
            for (int c = 1; c <= 10; c++) {
                String code = r + "" + c;
                boolean occ = occupied.contains(code);
                RoundedButton seatBtn = pillButton(code, occ ? new Color(51, 65, 85) : TOPBAR, occ ? MUTED : TEXT, 8);
                seatBtn.setEnabled(!occ);
                seatBtn.addActionListener(e -> {
                    if (selectedSeats.contains(code)) {
                        selectedSeats.remove(code);
                        seatBtn.setBaseColor(TOPBAR);
                    } else {
                        selectedSeats.add(code);
                        seatBtn.setBaseColor(GREEN);
                    }
                    lblSel.setText("Butacas seleccionadas: " + (selectedSeats.isEmpty() ? "Ninguna" : String.join(", ", selectedSeats)));
                });
                grid.add(seatBtn);
            }
        }
        center.add(grid, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(lblSel, BorderLayout.WEST);
        RoundedButton next = pillButton("Continuar a Boletos →", RED, TEXT, 10);
        next.addActionListener(e -> {
            if (selectedSeats.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Selecciona al menos una butaca.");
                return;
            }
            qtyAdulto = selectedSeats.size();
            qtyNino = 0;
            qtyMayor = 0;
            showStepTickets();
        });
        footer.add(next, BorderLayout.EAST);
        center.add(footer, BorderLayout.SOUTH);

        root.add(center, BorderLayout.CENTER);
        setBodyView("seats", root);
    }

    private void showStepTickets() {
        int disc = currentUpcoming ? 0 : catalogService.getDescuentoParaDia(selectedDayIdx);
        double factor = (100.0 - disc) / 100.0;
        double pA = Math.round(catalogService.getPrecioAdulto() * factor * 100.0) / 100.0;
        double pN = Math.round(catalogService.getPrecioNino() * factor * 100.0) / 100.0;
        double pM = Math.round(catalogService.getPrecioMayor() * factor * 100.0) / 100.0;

        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(20, 48, 24, 48));

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(label("Asigna tus " + selectedSeats.size() + " entradas" + (disc > 0 ? "  [-" + disc + "% DESCUENTO]" : ""), 20, true, TEXT), BorderLayout.WEST);
        RoundedButton back = pillButton("← Volver", CARD, TEXT, 10);
        back.addActionListener(e -> showStepSeats());
        bar.add(back, BorderLayout.EAST);
        top.add(bar, BorderLayout.NORTH);
        top.add(buildStepper(3), BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);

        JPanel list = new JPanel(new GridLayout(3, 1, 0, 14));
        list.setOpaque(false);
        JLabel lA = label(String.valueOf(qtyAdulto), 18, true, TEXT);
        JLabel lN = label(String.valueOf(qtyNino), 18, true, TEXT);
        JLabel lM = label(String.valueOf(qtyMayor), 18, true, TEXT);

        list.add(ticketRow("Entrada Adulto", "General 2D · S/ " + String.format(Locale.US, "%.2f", pA), lA,
                () -> { if (qtyAdulto > 0) { qtyAdulto--; lA.setText(String.valueOf(qtyAdulto)); } },
                () -> { if (qtyAdulto + qtyNino + qtyMayor < selectedSeats.size()) { qtyAdulto++; lA.setText(String.valueOf(qtyAdulto)); } }));
        list.add(ticketRow("Entrada Niño (2-8 años)", "Infantil · S/ " + String.format(Locale.US, "%.2f", pN), lN,
                () -> { if (qtyNino > 0) { qtyNino--; lN.setText(String.valueOf(qtyNino)); } },
                () -> { if (qtyAdulto + qtyNino + qtyMayor < selectedSeats.size()) { qtyNino++; lN.setText(String.valueOf(qtyNino)); } }));
        list.add(ticketRow("Entrada Adulto Mayor (+60)", "Preferencial · S/ " + String.format(Locale.US, "%.2f", pM), lM,
                () -> { if (qtyMayor > 0) { qtyMayor--; lM.setText(String.valueOf(qtyMayor)); } },
                () -> { if (qtyAdulto + qtyNino + qtyMayor < selectedSeats.size()) { qtyMayor++; lM.setText(String.valueOf(qtyMayor)); } }));

        JPanel center = new JPanel(new BorderLayout(0, 20));
        center.setOpaque(false);
        center.add(list, BorderLayout.NORTH);

        RoundedButton next = pillButton("Continuar a Dulcería →", RED, TEXT, 10);
        next.addActionListener(e -> {
            if (qtyAdulto + qtyNino + qtyMayor != selectedSeats.size()) {
                JOptionPane.showMessageDialog(this, "La suma de boletos debe ser exactamente " + selectedSeats.size());
                return;
            }
            showStepSnacks();
        });
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        foot.setOpaque(false);
        foot.add(next);
        center.add(foot, BorderLayout.SOUTH);

        root.add(center, BorderLayout.CENTER);
        setBodyView("tickets", root);
    }

    private JPanel ticketRow(String title, String sub, JLabel qtyLbl, Runnable onMinus, Runnable onPlus) {
        RoundedCard p = new RoundedCard(CARD, BORDER, BORDER);
        p.setLayout(new BorderLayout());
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(label(title, 16, true, TEXT));
        left.add(label(sub, 13, false, GOLD));
        p.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 6));
        right.setOpaque(false);
        RoundedButton m = pillButton("-", TOPBAR, TEXT, 8);
        RoundedButton plus = pillButton("+", TOPBAR, TEXT, 8);
        m.addActionListener(e -> onMinus.run());
        plus.addActionListener(e -> onPlus.run());
        right.add(m);
        right.add(qtyLbl);
        right.add(plus);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    private void showStepSnacks() {
        JPanel root = new JPanel(new BorderLayout(16, 14));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(20, 48, 24, 48));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(label("Dulcería LLAMA", 20, true, TEXT), BorderLayout.WEST);
        RoundedButton back = pillButton("← Volver", CARD, TEXT, 10);
        back.addActionListener(e -> showStepTickets());
        bar.add(back, BorderLayout.EAST);
        top.add(bar, BorderLayout.NORTH);
        top.add(buildStepper(4), BorderLayout.CENTER);

        JPanel subTop = new JPanel(new BorderLayout(0, 10));
        subTop.setOpaque(false);
        subTop.add(new JLabel(loadHdIcon("/imagenes/fondo/llama.png", 760, 175)), BorderLayout.NORTH);
        JPanel grid = new JPanel(new GridLayout(0, 4, 14, 14));
        grid.setBackground(BG);
        subTop.add(buildSnackCategoryTabs(() -> fillWizardSnacks(grid)), BorderLayout.SOUTH);
        top.add(subTop, BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);

        fillWizardSnacks(grid);
        root.add(wrapScroll(grid), BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        foot.setOpaque(false);
        RoundedButton next = pillButton("Ir a Pagar →", RED, TEXT, 10);
        next.addActionListener(e -> showStepPayment());
        foot.add(next);
        root.add(foot, BorderLayout.SOUTH);

        setBodyView("snacks", root);
    }

    private void fillWizardSnacks(JPanel grid) {
        grid.removeAll();
        for (var s : catalogService.getSnacks()) {
            if (!s.cat().equalsIgnoreCase(snackCategory)) continue;
            RoundedCard card = new RoundedCard(CARD, BORDER, GOLD);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            JLabel img = new JLabel(loadHdIcon(s.img(), 95, 95));
            img.setAlignmentX(CENTER_ALIGNMENT);
            JLabel name = label("<html><center>" + s.name() + "</center></html>", 13, true, TEXT);
            name.setAlignmentX(CENTER_ALIGNMENT);
            JLabel price = label(String.format(Locale.US, "S/ %.2f", s.price()), 15, true, GOLD);
            price.setAlignmentX(CENTER_ALIGNMENT);

            JLabel qLbl = label(String.valueOf(snackCart.getOrDefault(s.code(), 0)), 14, true, TEXT);
            RoundedButton minus = pillButton("-", TOPBAR, TEXT, 8);
            RoundedButton plus = pillButton("+", TOPBAR, TEXT, 8);
            minus.addActionListener(e -> {
                int v = Math.max(0, snackCart.getOrDefault(s.code(), 0) - 1);
                snackCart.put(s.code(), v);
                qLbl.setText(String.valueOf(v));
            });
            plus.addActionListener(e -> {
                int v = snackCart.getOrDefault(s.code(), 0) + 1;
                snackCart.put(s.code(), v);
                qLbl.setText(String.valueOf(v));
            });
            JPanel ctrl = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
            ctrl.setOpaque(false);
            ctrl.add(minus);
            ctrl.add(qLbl);
            ctrl.add(plus);

            card.add(img);
            card.add(name);
            card.add(price);
            card.add(ctrl);
            grid.add(card);
        }
        grid.revalidate();
        grid.repaint();
    }

    private void showStepPayment() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(20, 48, 24, 48));

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(label("Pago y Emisión de Ticket", 20, true, TEXT), BorderLayout.WEST);
        RoundedButton back = pillButton("← Volver", CARD, TEXT, 10);
        back.addActionListener(e -> showStepSnacks());
        bar.add(back, BorderLayout.EAST);
        top.add(bar, BorderLayout.NORTH);
        top.add(buildStepper(5), BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);

        JPanel split = new JPanel(new GridLayout(1, 2, 24, 0));
        split.setOpaque(false);

        RoundedCard form = new RoundedCard(CARD, BORDER, BORDER);
        form.setLayout(new GridLayout(0, 2, 10, 12));
        JComboBox<String> cbDoc = new JComboBox<>(new String[]{"DNI", "CE", "RUC"});
        JTextField txtDoc = inputField();
        JTextField txtName = inputField();
        JTextField txtEmail = inputField();
        JTextField txtPhone = inputField();
        JComboBox<String> cbPay = new JComboBox<>(new String[]{"Yape", "Tarjeta", "Efectivo"});

        form.add(label("Tipo Documento:", 12, false, MUTED)); form.add(cbDoc);
        form.add(label("Nro. Documento:", 12, false, MUTED)); form.add(txtDoc);
        form.add(label("Nombre Completo:", 12, false, MUTED)); form.add(txtName);
        form.add(label("Correo (ej: ana@gmail.com):", 12, false, MUTED)); form.add(txtEmail);
        form.add(label("Teléfono (9 dígitos):", 12, false, MUTED)); form.add(txtPhone);
        form.add(label("Método de Pago:", 12, false, MUTED)); form.add(cbPay);

        RoundedCard summary = new RoundedCard(CARD, BORDER, BORDER);
        summary.setLayout(new BorderLayout(0, 12));
        double total = computeTotal();
        StringBuilder sb = new StringBuilder("<html><div style='font-size:13px'>");
        sb.append("<b>Película:</b> ").append(currentMovie.getTitulo()).append("<br>");
        sb.append("<b>Función:</b> ").append(selectedDayLabel).append(" · ").append(selectedTime).append("<br>");
        sb.append("<b>Butacas:</b> ").append(String.join(", ", selectedSeats)).append("<br><br>");
        if (qtyAdulto > 0) sb.append(qtyAdulto).append("x Adulto<br>");
        if (qtyNino > 0) sb.append(qtyNino).append("x Niño<br>");
        if (qtyMayor > 0) sb.append(qtyMayor).append("x Adulto Mayor<br>");
        for (var s : catalogService.getSnacks()) {
            int q = snackCart.getOrDefault(s.code(), 0);
            if (q > 0) sb.append(q).append("x ").append(s.name()).append("<br>");
        }
        sb.append("</div></html>");
        summary.add(label(sb.toString(), 13, false, TEXT), BorderLayout.NORTH);
        summary.add(new JLabel(loadHdIcon("/imagenes/fondo/qr.png", 140, 140)), BorderLayout.CENTER);

        RoundedButton btnPay = pillButton(String.format(Locale.US, "Confirmar y Pagar S/ %.2f", total), GREEN, TEXT, 10);
        btnPay.addActionListener(e -> processPayment(cbDoc, txtDoc, txtName, txtEmail, txtPhone, cbPay));
        summary.add(btnPay, BorderLayout.SOUTH);

        split.add(form);
        split.add(summary);
        root.add(split, BorderLayout.CENTER);
        setBodyView("payment", root);
    }

    private double computeTotal() {
        int disc = currentUpcoming ? 0 : catalogService.getDescuentoParaDia(selectedDayIdx);
        double factor = (100.0 - disc) / 100.0;
        double total = qtyAdulto * Math.round(catalogService.getPrecioAdulto() * factor * 100.0) / 100.0
                + qtyNino * Math.round(catalogService.getPrecioNino() * factor * 100.0) / 100.0
                + qtyMayor * Math.round(catalogService.getPrecioMayor() * factor * 100.0) / 100.0;
        for (var s : catalogService.getSnacks()) {
            total += snackCart.getOrDefault(s.code(), 0) * s.price();
        }
        return total;
    }

    private void processPayment(JComboBox<String> cbDoc, JTextField txtDoc, JTextField txtName,
                                JTextField txtEmail, JTextField txtPhone, JComboBox<String> cbPay) {
        String tipoDoc = String.valueOf(cbDoc.getSelectedItem());
        String doc = txtDoc.getText().trim();
        String name = txtName.getText().trim();
        String email = txtEmail.getText().trim();
        String phone = txtPhone.getText().trim();

        if (!ValidationService.isValidDocument(tipoDoc, doc)) {
            JOptionPane.showMessageDialog(this, "Número de documento inválido para " + tipoDoc);
            return;
        }
        if (!name.matches("^[A-Za-zÁÉÍÓÚáéíóúÑñ ]{3,}$")) {
            JOptionPane.showMessageDialog(this, "Ingresa un nombre completo válido (solo letras).");
            return;
        }
        if (!ValidationService.isValidEmail(email)) {
            JOptionPane.showMessageDialog(this, "Correo inválido. Debe tener formato ejemplo@dominio.com");
            return;
        }
        if (!ValidationService.isValidPhone(phone)) {
            JOptionPane.showMessageDialog(this, "El teléfono debe tener exactamente 9 dígitos.");
            return;
        }

        try {
            int roomNum = ((currentMovie.getId() - 1) % 3) + 1;
            Sala sala = new Sala("SALA 0" + roomNum, roomNum, 60);
            Funcion funcion = new Funcion("FUN-" + System.currentTimeMillis(), selectedDayLabel, selectedTime, currentMovie, sala);
            Preventa prev = new Preventa();
            prev.setFuncion(funcion);
            for (String s : selectedSeats) prev.agregarAsiento(new Asiento(s, s, "Ocupado"));

            String ventaId = "DESK-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + (1000 + new java.security.SecureRandom().nextInt(9000));
            Venta venta = new Venta(ventaId, prev);
            int disc = currentUpcoming ? 0 : catalogService.getDescuentoParaDia(selectedDayIdx);
            double f = (100.0 - disc) / 100.0;
            int idx = 1;
            if (qtyAdulto > 0) venta.agregarDetalle(new Detalle_Venta("D-" + idx++, new Entrada("ENT-ADU", "Entrada Adulto", Math.round(catalogService.getPrecioAdulto() * f * 100.0) / 100.0, "Adulto"), qtyAdulto));
            if (qtyNino > 0) venta.agregarDetalle(new Detalle_Venta("D-" + idx++, new Entrada("ENT-NIN", "Entrada Niño", Math.round(catalogService.getPrecioNino() * f * 100.0) / 100.0, "Niño"), qtyNino));
            if (qtyMayor > 0) venta.agregarDetalle(new Detalle_Venta("D-" + idx++, new Entrada("ENT-MAY", "Entrada Adulto Mayor", Math.round(catalogService.getPrecioMayor() * f * 100.0) / 100.0, "Adulto Mayor"), qtyMayor));
            for (var s : catalogService.getSnacks()) {
                int q = snackCart.getOrDefault(s.code(), 0);
                if (q > 0) {
                    Producto prod = catalogService.toDomainProduct(s.code());
                    if (prod != null) venta.agregarDetalle(new Detalle_Venta("D-" + idx++, prod, q));
                }
            }

            Cliente cli = new Cliente(doc, name, email, phone);
            prev.setCliente(cli);
            Ticket ticket = new Ticket("TKT-" + ventaId, "QR-" + ventaId, venta);

            ventaService.registrarVenta(venta, cli, tipoDoc, String.valueOf(cbPay.getSelectedItem()), ticket);
            MonitoringService.getInstance().recordSale();

            GeneradorPDF pdf = new GeneradorPDF();
            pdf.agregarLinea("LLAMA CINE - COMPROBANTE DE VENTA");
            pdf.agregarLinea("Venta: " + ventaId + " | Ticket: " + ticket.getTicketID());
            pdf.agregarLinea("Cliente: " + name + " (" + doc + ")");
            pdf.agregarLinea("Pelicula: " + currentMovie.getTitulo() + " | " + selectedDayLabel + " " + selectedTime);
            pdf.agregarLinea("Asientos: " + String.join(", ", selectedSeats));
            pdf.agregarLinea(String.format(Locale.US, "TOTAL: S/ %.2f", venta.getTotal()));
            String pdfPath = pdf.generarArchivo("Boleta_" + ventaId);

            JOptionPane.showMessageDialog(this,
                    "¡Compra Confirmada!\nVenta: " + ventaId + "\nComprobante PDF guardado en:\n" + pdfPath,
                    "Compra Exitosa", JOptionPane.INFORMATION_MESSAGE);
            showCartelera();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al procesar la venta: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setBodyView(String name, JComponent comp) {
        body.add(comp, name);
        cards.show(body, name);
        body.revalidate();
        body.repaint();
    }

    private JScrollPane wrapScroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(null);
        sp.getViewport().setBackground(BG);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    private RoundedButton pillButton(String text, Color bg, Color fg, int radius) {
        return new RoundedButton(text, bg, fg, radius);
    }

    private JLabel label(String text, int size, boolean bold, Color fg) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(fg);
        return l;
    }

    private JTextField inputField() {
        JTextField tf = new JTextField();
        tf.setBackground(TOPBAR);
        tf.setForeground(TEXT);
        tf.setCaretColor(TEXT);
        tf.setBorder(BorderFactory.createCompoundBorder(new LineBorder(BORDER), new EmptyBorder(6, 8, 6, 8)));
        return tf;
    }

    private List<String> realDays() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("es-PE"));
        List<String> list = new ArrayList<>();
        LocalDate hoy = LocalDate.now();
        for (int i = 0; i < 3; i++) list.add(hoy.plusDays(i).format(fmt).toUpperCase());
        return list;
    }

    private ImageIcon loadHdIcon(String path, int w, int h) {
        BufferedImage raw = loadRawImage(path);
        if (raw == null) return new ImageIcon(new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB));
        BufferedImage dest = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = dest.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(raw, 0, 0, w, h, null);
        g2.dispose();
        return new ImageIcon(dest);
    }

    private BufferedImage loadRawImage(String path) {
        try {
            ImageIcon ic = null;
            if (path != null && path.startsWith("/uploads/")) {
                Path f = Paths.get("uploads", path.substring("/uploads/".length()));
                if (Files.exists(f)) ic = new ImageIcon(f.toString());
            } else if (path != null && !path.isBlank()) {
                var res = getClass().getResource(path);
                if (res != null) ic = new ImageIcon(res);
            }
            if (ic != null && ic.getIconWidth() > 0) {
                BufferedImage bi = new BufferedImage(ic.getIconWidth(), ic.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = bi.createGraphics();
                g.drawImage(ic.getImage(), 0, 0, null);
                g.dispose();
                return bi;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    // === COMPONENTES PERSONALIZADOS ESTILO WEB (CARRUSEL BLUR + HOVER + BOTONES PILL) ===

    private final class HeroCarouselPanel extends JPanel {
        private final List<Pelicula> movies;
        private final JLabel lblTitle = label("", 34, true, TEXT);
        private final JLabel lblMeta = label("", 13, false, MUTED);
        private final JLabel lblSinopsis = label("", 14, false, new Color(203, 213, 225));
        private final JLabel lblPoster = new JLabel();
        private final JPanel dotsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        private final RoundedButton btnBuy = pillButton("Comprar Entradas", RED, TEXT, 10);
        private BufferedImage blurredBg;

        HeroCarouselPanel(List<Pelicula> movies) {
            this.movies = movies;
            setOpaque(false);
            setLayout(new BorderLayout(24, 0));
            setBorder(new EmptyBorder(26, 22, 26, 36));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 355));
            setPreferredSize(new Dimension(1100, 355));
            setAlignmentX(LEFT_ALIGNMENT);

            RoundedButton prev = pillButton("‹", TOPBAR, TEXT, 999);
            RoundedButton next = pillButton("›", TOPBAR, TEXT, 999);
            prev.setPreferredSize(new Dimension(38, 38));
            next.setPreferredSize(new Dimension(38, 38));
            prev.addActionListener(e -> { showIndex(heroIdx - 1); restartTimer(); });
            next.addActionListener(e -> { showIndex(heroIdx + 1); restartTimer(); });

            JPanel leftWrap = new JPanel(new BorderLayout(16, 0));
            leftWrap.setOpaque(false);
            JPanel prevBox = new JPanel(new GridBagLayout()); prevBox.setOpaque(false); prevBox.add(prev);
            leftWrap.add(prevBox, BorderLayout.WEST);

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            JLabel badge = label("  EN CARTELERA HOY  ", 11, true, Color.BLACK);
            badge.setOpaque(true);
            badge.setBackground(GOLD);

            dotsPanel.setOpaque(false);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
            actions.setOpaque(false);
            actions.setAlignmentX(LEFT_ALIGNMENT);
            actions.add(btnBuy);
            actions.add(dotsPanel);

            info.add(badge);
            info.add(Box.createVerticalStrut(10));
            info.add(lblTitle);
            info.add(Box.createVerticalStrut(4));
            info.add(lblMeta);
            info.add(Box.createVerticalStrut(10));
            info.add(lblSinopsis);
            info.add(Box.createVerticalStrut(16));
            info.add(actions);
            leftWrap.add(info, BorderLayout.CENTER);

            JPanel rightWrap = new JPanel(new BorderLayout(16, 0));
            rightWrap.setOpaque(false);
            lblPoster.setBorder(new LineBorder(GOLD, 2));
            JPanel nextBox = new JPanel(new GridBagLayout()); nextBox.setOpaque(false); nextBox.add(next);
            rightWrap.add(lblPoster, BorderLayout.CENTER);
            rightWrap.add(nextBox, BorderLayout.EAST);

            add(leftWrap, BorderLayout.CENTER);
            add(rightWrap, BorderLayout.EAST);

            showIndex(0);
            restartTimer();
        }

        private void restartTimer() {
            if (heroTimer != null) heroTimer.stop();
            heroTimer = new Timer(5000, e -> showIndex(heroIdx + 1));
            heroTimer.start();
        }

        private void showIndex(int idx) {
            if (movies.isEmpty()) return;
            heroIdx = (idx + movies.size()) % movies.size();
            Pelicula p = movies.get(heroIdx);
            lblTitle.setText(p.getTitulo());
            lblMeta.setText(p.getDuracion() + "  ·  " + p.getClasificacion());
            lblSinopsis.setText("<html><div style='width:540px'>" + p.getSinopsis() + "</div></html>");
            lblPoster.setIcon(loadHdIcon(p.getRutaImagen(), 200, 295));
            for (var l : btnBuy.getActionListeners()) btnBuy.removeActionListener(l);
            btnBuy.addActionListener(e -> startBooking(p, false));

            dotsPanel.removeAll();
            for (int i = 0; i < movies.size(); i++) {
                final int target = i;
                JPanel dot = new JPanel();
                dot.setBackground(i == heroIdx ? GOLD : new Color(255, 255, 255, 80));
                dot.setPreferredSize(new Dimension(i == heroIdx ? 24 : 10, 10));
                dot.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                dot.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) { showIndex(target); restartTimer(); }
                });
                dotsPanel.add(dot);
            }
            blurredBg = createBlurredBackdrop(p.getRutaImagen());
            revalidate();
            repaint();
        }

        private BufferedImage createBlurredBackdrop(String path) {
            BufferedImage raw = loadRawImage(path);
            if (raw == null) return null;
            BufferedImage small = new BufferedImage(32, 18, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gs = small.createGraphics();
            gs.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            gs.drawImage(raw, 0, 0, 32, 18, null);
            gs.dispose();
            return small;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape clip = new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g2.setClip(clip);
            g2.setColor(TOPBAR);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (blurredBg != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.drawImage(blurredBg, 0, 0, getWidth(), getHeight(), null);
            }
            GradientPaint gp = new GradientPaint(0, 0, new Color(7, 11, 25, 240), getWidth(), 0, new Color(7, 11, 25, 130));
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setClip(null);
            g2.setColor(BORDER);
            g2.draw(clip);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class CoverPosterPanel extends JPanel {
        private final BufferedImage img;
        private final int arc;

        CoverPosterPanel(BufferedImage img, int arc) {
            this.img = img;
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (img == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            java.awt.geom.Area clip = new java.awt.geom.Area(new RoundRectangle2D.Double(1, 1, w - 2, h + arc, arc, arc));
            g2.setClip(clip);

            double scale = Math.max((double) w / img.getWidth(), (double) h / img.getHeight());
            int dw = (int) Math.round(img.getWidth() * scale);
            int dh = (int) Math.round(img.getHeight() * scale);
            int dx = (w - dw) / 2;
            int dy = (h - dh) / 2;
            g2.drawImage(img, dx, dy, dw, dh, null);
            g2.dispose();
        }
    }

    private static final class RoundedCard extends JPanel {
        private final Color bg;
        private final Color normalBorder;
        private final Color hoverBorder;
        private Color currentBorder;
        private boolean hovered = false;

        RoundedCard(Color bg, Color normalBorder, Color hoverBorder) {
            this(bg, normalBorder, hoverBorder, 14);
        }

        RoundedCard(Color bg, Color normalBorder, Color hoverBorder, int padding) {
            this.bg = bg;
            this.normalBorder = normalBorder;
            this.hoverBorder = hoverBorder;
            this.currentBorder = normalBorder;
            setOpaque(false);
            setBorder(new EmptyBorder(padding, padding, padding, padding));
            if (!normalBorder.equals(hoverBorder)) {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { setHovered(true); }
                    @Override public void mouseExited(MouseEvent e) { checkHoverExit(); }
                });
            }
        }

        void setHovered(boolean h) {
            if (normalBorder.equals(hoverBorder)) return;
            this.hovered = h;
            this.currentBorder = h ? hoverBorder : normalBorder;
            repaint();
        }

        void checkHoverExit() {
            if (!isShowing()) { setHovered(false); return; }
            Point p = MouseInfo.getPointerInfo().getLocation();
            SwingUtilities.convertPointFromScreen(p, this);
            if (!contains(p)) setHovered(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        protected void paintBorder(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(currentBorder);
            g2.setStroke(new BasicStroke(hovered ? 2f : 1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
        }
    }

    private static final class RoundedButton extends JButton {
        private Color baseColor;
        private final int radius;
        private boolean hover = false;

        RoundedButton(String text, Color bg, Color fg, int radius) {
            super(text);
            this.baseColor = bg;
            this.radius = radius;
            setForeground(fg);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setBorder(new EmptyBorder(9, 16, 9, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        void setBaseColor(Color c) {
            this.baseColor = c;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = hover && isEnabled() ? baseColor.brighter() : baseColor;
            int r = radius > 100 ? getHeight() : radius;
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, r, r);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
