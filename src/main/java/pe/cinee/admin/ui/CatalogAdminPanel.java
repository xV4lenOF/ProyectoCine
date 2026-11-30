package pe.cinee.admin.ui;

import CLASES.Pelicula;
import pe.cinee.service.CarteleraService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Panel de gestión de Cartelera y Próximamente en Cinee Admin Desktop.
 */
public final class CatalogAdminPanel extends JPanel {

    private final CarteleraService service = CarteleraService.getInstance();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Título", "Sección", "Duración", "Clasificación"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JTextField txtTitle = new JTextField();
    private final JTextField txtSinopsis = new JTextField();
    private final JTextField txtDur = new JTextField("2 hr 00 min");
    private final JTextField txtClas = new JTextField("| +14 | APT");
    private final JTextField txtHor = new JTextField("03:00 PM, 06:00 PM, 09:00 PM");
    private final JComboBox<String> cbSection = new JComboBox<>(new String[]{"En Cartelera", "Próximamente"});
    private Integer editingId = null;
    private String selectedImgPath = "";
    private final JLabel lblImgPreview = new JLabel("Sin imagen", SwingConstants.CENTER);

    public CatalogAdminPanel() {
        setLayout(new BorderLayout(16, 16));
        setBackground(Ui.BG);
        setBorder(new EmptyBorder(24, 25, 24, 25));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Ui.label("Gestionar Cartelera y Próximamente", 24, true, Ui.TEXT), BorderLayout.WEST);
        JButton btnReset = Ui.button("Restablecer Original", Ui.CARD_ALT);
        btnReset.addActionListener(e -> { service.resetMovies(); refreshData(); });
        head.add(btnReset, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);

        Ui.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedMovie();
        });

        JPanel left = new JPanel(new BorderLayout(0, 10));
        left.setOpaque(false);
        left.add(Ui.scroll(table), BorderLayout.CENTER);
        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftBtns.setOpaque(false);
        JButton btnMove = Ui.button("Mover Cartelera / Próximamente", new Color(202, 138, 4));
        JButton btnDelete = Ui.button("Eliminar Película", new Color(127, 29, 29));
        btnMove.addActionListener(e -> moveSelected());
        btnDelete.addActionListener(e -> deleteSelected());
        leftBtns.add(btnMove);
        leftBtns.add(btnDelete);
        left.add(leftBtns, BorderLayout.SOUTH);

        JPanel form = new JPanel();
        form.setBackground(Ui.CARD);
        form.setBorder(new EmptyBorder(16, 16, 16, 16));
        form.setPreferredSize(new Dimension(380, 0));
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        lblImgPreview.setPreferredSize(new Dimension(140, 180));
        lblImgPreview.setMaximumSize(new Dimension(140, 180));
        lblImgPreview.setForeground(Ui.MUTED);
        lblImgPreview.setBorder(BorderFactory.createDashedBorder(Ui.BORDER));
        lblImgPreview.setAlignmentX(LEFT_ALIGNMENT);

        JButton btnChooseImg = Ui.button("Subir Imagen...", Ui.CARD_ALT);
        btnChooseImg.addActionListener(e -> chooseImage());

        form.add(Ui.label("Vista previa / Póster", 12, true, Ui.TEXT));
        form.add(Box.createVerticalStrut(6));
        form.add(lblImgPreview);
        form.add(Box.createVerticalStrut(6));
        form.add(btnChooseImg);
        form.add(Box.createVerticalStrut(10));
        addField(form, "Título", txtTitle);
        addField(form, "Sinopsis", txtSinopsis);
        addField(form, "Duración", txtDur);
        addField(form, "Clasificación", txtClas);
        addField(form, "Horarios (coma)", txtHor);
        form.add(Ui.label("Sección", 11, false, Ui.MUTED));
        cbSection.setAlignmentX(LEFT_ALIGNMENT);
        cbSection.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        form.add(cbSection);
        form.add(Box.createVerticalStrut(12));

        JPanel formActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        formActions.setOpaque(false);
        formActions.setAlignmentX(LEFT_ALIGNMENT);
        JButton btnSave = Ui.button("Guardar Película", Ui.RED);
        JButton btnClear = Ui.button("Nueva (En Blanco)", Ui.CARD_ALT);
        btnSave.addActionListener(e -> saveMovie());
        btnClear.addActionListener(e -> clearForm());
        formActions.add(btnSave);
        formActions.add(btnClear);
        form.add(formActions);

        add(left, BorderLayout.CENTER);
        add(form, BorderLayout.EAST);
        refreshData();
    }

    private void addField(JPanel p, String label, JTextField tf) {
        p.add(Ui.label(label, 11, false, Ui.MUTED));
        tf.setAlignmentX(LEFT_ALIGNMENT);
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        p.add(tf);
        p.add(Box.createVerticalStrut(6));
    }

    public void refreshData() {
        model.setRowCount(0);
        for (Pelicula p : service.getDisponibles()) {
            model.addRow(new Object[]{p.getId(), p.getTitulo(), "En Cartelera", p.getDuracion(), p.getClasificacion()});
        }
        for (Pelicula p : service.getProximamente()) {
            model.addRow(new Object[]{p.getId(), p.getTitulo(), "Próximamente", p.getDuracion(), p.getClasificacion()});
        }
    }

    private void loadSelectedMovie() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        int id = (int) model.getValueAt(r, 0);
        service.findById(id).ifPresent(p -> {
            editingId = p.getId();
            txtTitle.setText(p.getTitulo());
            txtSinopsis.setText(p.getSinopsis());
            txtDur.setText(p.getDuracion());
            txtClas.setText(p.getClasificacion());
            boolean prox = "Próximamente".equals(model.getValueAt(r, 2));
            cbSection.setSelectedIndex(prox ? 1 : 0);
            if (p.getHorariosPorDia() != null && p.getHorariosPorDia().length > 0) {
                txtHor.setText(String.join(", ", p.getHorariosPorDia()[0]));
            }
            selectedImgPath = p.getRutaImagen();
            updatePreviewIcon(selectedImgPath);
        });
    }

    private void chooseImage() {
        JFileChooser ch = new JFileChooser();
        if (ch.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            Path src = ch.getSelectedFile().toPath();
            Path dir = Paths.get("uploads");
            Files.createDirectories(dir);
            String name = "img_" + System.currentTimeMillis() + "_" + src.getFileName().toString();
            Path dst = dir.resolve(name);
            Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
            selectedImgPath = "/uploads/" + name;
            updatePreviewIcon(selectedImgPath);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al cargar imagen: " + ex.getMessage());
        }
    }

    private void updatePreviewIcon(String path) {
        try {
            ImageIcon icon = null;
            if (path != null && path.startsWith("/uploads/")) {
                Path f = Paths.get("uploads", path.substring("/uploads/".length()));
                if (Files.exists(f)) icon = new ImageIcon(f.toString());
            } else if (path != null && !path.isBlank()) {
                var res = getClass().getResource(path);
                if (res != null) icon = new ImageIcon(res);
            }
            if (icon != null) {
                Image scaled = icon.getImage().getScaledInstance(130, 175, Image.SCALE_SMOOTH);
                lblImgPreview.setIcon(new ImageIcon(scaled));
                lblImgPreview.setText("");
                return;
            }
        } catch (Exception ignored) {
        }
        lblImgPreview.setIcon(null);
        lblImgPreview.setText("Sin imagen");
    }

    private void saveMovie() {
        if (txtTitle.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "El título es obligatorio.");
            return;
        }
        String[] slots = txtHor.getText().split(",");
        for (int i = 0; i < slots.length; i++) slots[i] = slots[i].trim();
        boolean prox = cbSection.getSelectedIndex() == 1;
        String img = selectedImgPath == null || selectedImgPath.isBlank() ? "/imagenes/cartelera/Scream7.jpg" : selectedImgPath;
        service.saveOrUpdateMovie(editingId, txtTitle.getText().trim(), txtSinopsis.getText().trim(),
                txtDur.getText().trim(), txtClas.getText().trim(), img, new String[][]{slots, slots, slots}, prox);
        refreshData();
        clearForm();
        JOptionPane.showMessageDialog(this, "Película guardada (sincronizada con la Web).");
    }

    private void moveSelected() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        int id = (int) model.getValueAt(r, 0);
        boolean toProx = !"Próximamente".equals(model.getValueAt(r, 2));
        service.moveMovie(id, toProx);
        refreshData();
    }

    private void deleteSelected() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        int id = (int) model.getValueAt(r, 0);
        service.deleteMovie(id);
        refreshData();
        clearForm();
    }

    private void clearForm() {
        editingId = null;
        selectedImgPath = "";
        txtTitle.setText("");
        txtSinopsis.setText("");
        updatePreviewIcon("");
    }
}
