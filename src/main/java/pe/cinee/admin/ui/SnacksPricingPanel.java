package pe.cinee.admin.ui;

import pe.cinee.service.CarteleraService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * Panel de gestión de Dulcería, Tarifas de Entradas y Descuentos por Día.
 */
public final class SnacksPricingPanel extends JPanel {

    private final CarteleraService service = CarteleraService.getInstance();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Código", "Categoría", "Producto", "Precio (S/)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JTextField txtCode = new JTextField();
    private final JTextField txtName = new JTextField();
    private final JComboBox<String> cbCat = new JComboBox<>(new String[]{"PALOMITAS", "BEBIDAS", "COMBOS"});
    private final JTextField txtPrice = new JTextField("15.00");

    private final JTextField txtAdulto = new JTextField("22.00");
    private final JTextField txtNino = new JTextField("13.00");
    private final JTextField txtMayor = new JTextField("16.00");
    private final JTextField txtD0 = new JTextField("0");
    private final JTextField txtD1 = new JTextField("0");
    private final JTextField txtD2 = new JTextField("0");

    public SnacksPricingPanel() {
        setLayout(new GridLayout(1, 2, 18, 0));
        setBackground(Ui.BG);
        setBorder(new EmptyBorder(24, 25, 24, 25));

        // IZQUIERDA: DULCERÍA
        JPanel left = new JPanel(new BorderLayout(0, 12));
        left.setBackground(Ui.CARD);
        left.setBorder(new EmptyBorder(16, 16, 16, 16));
        left.add(Ui.label("Dulcería (Productos y Precios)", 18, true, Ui.TEXT), BorderLayout.NORTH);
        Ui.styleTable(table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                int r = table.getSelectedRow();
                txtCode.setText(String.valueOf(model.getValueAt(r, 0)));
                cbCat.setSelectedItem(String.valueOf(model.getValueAt(r, 1)));
                txtName.setText(String.valueOf(model.getValueAt(r, 2)));
                txtPrice.setText(String.valueOf(model.getValueAt(r, 3)));
            }
        });
        left.add(Ui.scroll(table), BorderLayout.CENTER);

        JPanel snackForm = new JPanel(new GridLayout(0, 2, 8, 8));
        snackForm.setOpaque(false);
        snackForm.add(Ui.label("Código:", 11, false, Ui.MUTED)); snackForm.add(txtCode);
        snackForm.add(Ui.label("Categoría:", 11, false, Ui.MUTED)); snackForm.add(cbCat);
        snackForm.add(Ui.label("Nombre:", 11, false, Ui.MUTED)); snackForm.add(txtName);
        snackForm.add(Ui.label("Precio S/:", 11, false, Ui.MUTED)); snackForm.add(txtPrice);

        JButton btnSaveSnk = Ui.button("Guardar Producto", Ui.RED);
        JButton btnDelSnk = Ui.button("Eliminar", new Color(127, 29, 29));
        JButton btnResetSnk = Ui.button("Restablecer", Ui.CARD_ALT);
        btnSaveSnk.addActionListener(e -> saveSnack());
        btnDelSnk.addActionListener(e -> deleteSnack());
        btnResetSnk.addActionListener(e -> { service.resetSnacks(); refreshData(); });
        JPanel snkBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        snkBtns.setOpaque(false);
        snkBtns.add(btnSaveSnk); snkBtns.add(btnDelSnk); snkBtns.add(btnResetSnk);

        JPanel leftSouth = new JPanel(new BorderLayout(0, 8));
        leftSouth.setOpaque(false);
        leftSouth.add(snackForm, BorderLayout.CENTER);
        leftSouth.add(snkBtns, BorderLayout.SOUTH);
        left.add(leftSouth, BorderLayout.SOUTH);

        // DERECHA: TARIFAS Y DESCUENTOS
        JPanel right = new JPanel(new BorderLayout(0, 14));
        right.setBackground(Ui.CARD);
        right.setBorder(new EmptyBorder(16, 16, 16, 16));
        right.add(Ui.label("Tarifas de Entradas y Descuentos (%)", 18, true, Ui.TEXT), BorderLayout.NORTH);

        JPanel pForm = new JPanel(new GridLayout(0, 2, 10, 12));
        pForm.setOpaque(false);
        pForm.add(Ui.label("Precio Adulto (S/):", 12, false, Ui.MUTED)); pForm.add(txtAdulto);
        pForm.add(Ui.label("Precio Niño (S/):", 12, false, Ui.MUTED)); pForm.add(txtNino);
        pForm.add(Ui.label("Precio Adulto Mayor (S/):", 12, false, Ui.MUTED)); pForm.add(txtMayor);
        pForm.add(Ui.label("Descuento Día 1 (HOY) %:", 12, false, Ui.MUTED)); pForm.add(txtD0);
        pForm.add(Ui.label("Descuento Día 2 (MAÑANA) %:", 12, false, Ui.MUTED)); pForm.add(txtD1);
        pForm.add(Ui.label("Descuento Día 3 %:", 12, false, Ui.MUTED)); pForm.add(txtD2);

        JButton btnSavePrice = Ui.button("Guardar Tarifas y Descuentos", new Color(26, 115, 62));
        btnSavePrice.addActionListener(e -> savePricing());

        JPanel rightTop = new JPanel(new BorderLayout(0, 14));
        rightTop.setOpaque(false);
        rightTop.add(pForm, BorderLayout.NORTH);
        rightTop.add(btnSavePrice, BorderLayout.SOUTH);
        right.add(rightTop, BorderLayout.CENTER);

        add(left);
        add(right);
        refreshData();
    }

    public void refreshData() {
        model.setRowCount(0);
        for (var s : service.getSnacks()) {
            model.addRow(new Object[]{s.code(), s.cat(), s.name(), String.format(java.util.Locale.US, "%.2f", s.price())});
        }
        txtAdulto.setText(String.valueOf(service.getPrecioAdulto()));
        txtNino.setText(String.valueOf(service.getPrecioNino()));
        txtMayor.setText(String.valueOf(service.getPrecioMayor()));
        txtD0.setText(String.valueOf(service.getDescuentoParaDia(0)));
        txtD1.setText(String.valueOf(service.getDescuentoParaDia(1)));
        txtD2.setText(String.valueOf(service.getDescuentoParaDia(2)));
    }

    private void saveSnack() {
        try {
            service.saveOrUpdateSnack(txtCode.getText().trim(), String.valueOf(cbCat.getSelectedItem()),
                    txtName.getText().trim(), Double.parseDouble(txtPrice.getText().trim()), "/imagenes/comida/Combo1.png");
            refreshData();
            JOptionPane.showMessageDialog(this, "Producto guardado (sincronizado con la Web).");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Verifica los datos: " + ex.getMessage());
        }
    }

    private void deleteSnack() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        service.deleteSnack(String.valueOf(model.getValueAt(r, 0)));
        refreshData();
    }

    private void savePricing() {
        try {
            service.updatePricing(
                    Double.parseDouble(txtAdulto.getText().trim()),
                    Double.parseDouble(txtNino.getText().trim()),
                    Double.parseDouble(txtMayor.getText().trim()),
                    Integer.parseInt(txtD0.getText().trim()),
                    Integer.parseInt(txtD1.getText().trim()),
                    Integer.parseInt(txtD2.getText().trim())
            );
            JOptionPane.showMessageDialog(this, "Tarifas y descuentos actualizados en tiempo real.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Valores numéricos inválidos: " + ex.getMessage());
        }
    }
}
