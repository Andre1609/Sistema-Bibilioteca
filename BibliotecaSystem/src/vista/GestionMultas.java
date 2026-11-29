package vista;

import controlador.MultaController;
import controlador.Resultado;
import modelo.MultaDetalle;
import modelo.PrestamoVencido;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class GestionMultas extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final MultaController multaController = new MultaController();
    private List<PrestamoVencido> vencidos = List.of();
    private List<MultaDetalle> multas = List.of();
    private DefaultTableModel modeloVencidos, modeloMultas;
    private JTable tablaVencidos, tablaMultas;
    private JButton btnGenerarMulta, btnPagarMulta, btnActualizar;
    private JLabel lblTotal, lblModoConsulta;

    public GestionMultas() {
        initComponents();
        aplicarPermisos();
        cargarTablas();
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(new Color(40, 40, 40));

        JPanel panelVencidos = new JPanel(new BorderLayout());
        panelVencidos.setBackground(new Color(30, 30, 30));
        panelVencidos.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.RED),
            "Préstamos Vencidos",
            0, 0, new Font("Arial", Font.BOLD, 13), Color.RED
        ));

        String[] colVencidos = {"ID Préstamo", "Estudiante", "Código", "Fecha Vencimiento",
                                "Días Vencido", "Días Cobrados", "Por Cobrar", "Estado de la multa"};
        modeloVencidos = crearModelo(colVencidos);
        tablaVencidos = crearTabla(modeloVencidos, new Color(178, 34, 34));
        JScrollPane scrollVencidos = new JScrollPane(tablaVencidos);
        scrollVencidos.getViewport().setBackground(new Color(50, 50, 50));
        scrollVencidos.setPreferredSize(new Dimension(0, 170));
        panelVencidos.add(scrollVencidos, BorderLayout.CENTER);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        panelBotones.setBackground(new Color(30, 30, 30));
        btnGenerarMulta = boton("GENERAR MULTA", new Color(178, 34, 34));
        btnActualizar = boton("ACTUALIZAR", new Color(70, 130, 180));
        btnGenerarMulta.addActionListener(e -> generarMulta());
        btnActualizar.addActionListener(e -> cargarTablas());
        panelBotones.add(btnGenerarMulta);
        panelBotones.add(btnActualizar);
        lblModoConsulta = new JLabel("Modo consulta: solo un administrador puede generar o cobrar multas.");
        lblModoConsulta.setForeground(UITheme.MUTED);
        lblModoConsulta.setFont(UITheme.SMALL);
        panelBotones.add(lblModoConsulta);
        panelVencidos.add(panelBotones, BorderLayout.SOUTH);
        add(panelVencidos, BorderLayout.NORTH);

        JPanel panelMultas = new JPanel(new BorderLayout());
        panelMultas.setBackground(new Color(30, 30, 30));
        panelMultas.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.WHITE),
            "Listado de Multas",
            0, 0, new Font("Arial", Font.BOLD, 13), Color.WHITE
        ));

        String[] colMultas = {"ID Multa", "Estudiante", "Código", "Fecha Vencimiento",
                              "Días", "Monto", "Generada", "Estado"};
        modeloMultas = crearModelo(colMultas);
        tablaMultas = crearTabla(modeloMultas, new Color(70, 130, 180));
        JScrollPane scrollMultas = new JScrollPane(tablaMultas);
        scrollMultas.getViewport().setBackground(new Color(50, 50, 50));
        panelMultas.add(scrollMultas, BorderLayout.CENTER);

        JPanel panelPagar = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 5));
        panelPagar.setBackground(new Color(30, 30, 30));
        lblTotal = new JLabel(" ");
        lblTotal.setForeground(Color.WHITE);
        lblTotal.setFont(new Font("Arial", Font.BOLD, 13));
        btnPagarMulta = boton("MARCAR COMO PAGADA", new Color(0, 128, 0));
        btnPagarMulta.addActionListener(e -> pagarMulta());
        panelPagar.add(lblTotal);
        panelPagar.add(btnPagarMulta);
        panelMultas.add(panelPagar, BorderLayout.SOUTH);
        add(panelMultas, BorderLayout.CENTER);
    }

    private void aplicarPermisos() {
        boolean gestion = multaController.puedeGestionar();
        btnGenerarMulta.setEnabled(gestion);
        btnPagarMulta.setEnabled(gestion);
        lblModoConsulta.setVisible(!gestion);
    }

    private void cargarTablas() {
        String error = null;
        Resultado<List<PrestamoVencido>> resultadoVencidos = multaController.listarVencidos();
        if (resultadoVencidos.exitoso()) {
            llenarVencidos(resultadoVencidos.dato());
        } else {
            error = resultadoVencidos.mensaje();
        }
        Resultado<List<MultaDetalle>> resultadoMultas = multaController.listarMultas();
        if (resultadoMultas.exitoso()) {
            llenarMultas(resultadoMultas.dato());
        } else if (error == null) {
            error = resultadoMultas.mensaje();
        }
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Multas", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void llenarVencidos(List<PrestamoVencido> lista) {
        vencidos = lista;
        modeloVencidos.setRowCount(0);
        for (PrestamoVencido v : lista) {
            modeloVencidos.addRow(new Object[] {
                v.idPrestamo(), v.estudiante(), v.codigo(),
                v.fechaVencimiento().format(FECHA),
                v.diasVencido() + " día(s)",
                v.diasCubiertos() + " día(s)",
                dinero(v.montoPorCobrar()),
                estadoDe(v)
            });
        }
    }

    private String estadoDe(PrestamoVencido v) {
        if (v.diasPorCobrar() > 0) {
            String base = "Por generar · " + dinero(v.montoPorCobrar());
            return v.tienePendientes() ? base + " · con multa pendiente" : base;
        }
        return v.tienePendientes()
            ? "Multa pendiente de pago"
            : "Multa pagada · falta devolver el libro";
    }

    private void llenarMultas(List<MultaDetalle> lista) {
        multas = lista;
        modeloMultas.setRowCount(0);
        BigDecimal pendiente = BigDecimal.ZERO;
        for (MultaDetalle m : lista) {
            if (!m.pagada()) {
                pendiente = pendiente.add(m.monto());
            }
            modeloMultas.addRow(new Object[] {
                m.idMulta(), m.estudiante(), m.codigo(),
                m.fechaVencimiento().format(FECHA),
                m.dias() + " día(s)",
                dinero(m.monto()),
                formatear(m.fechaGeneracion()),
                m.pagada() ? "PAGADA · " + formatear(m.fechaPago()) : "PENDIENTE"
            });
        }
        lblTotal.setText("Total pendiente de cobro: " + dinero(pendiente));
    }

    private void generarMulta() {
        int fila = tablaVencidos.getSelectedRow();
        if (fila < 0 || fila >= vencidos.size()) {
            JOptionPane.showMessageDialog(this, "Seleccione un préstamo vencido.");
            return;
        }
        PrestamoVencido vencido = vencidos.get(fila);
        if (vencido.diasPorCobrar() <= 0) {
            JOptionPane.showMessageDialog(this,
                "Este préstamo no tiene días de retraso sin cobrar.\n"
                + "Cuando el libro se devuelva, se cobrarán los días que falten.");
            return;
        }
        int confirmacion = JOptionPane.showConfirmDialog(this,
            "¿Generar una multa de " + dinero(vencido.montoPorCobrar()) + "?\n"
            + vencido.estudiante() + " - " + vencido.diasPorCobrar() + " día(s) de retraso sin cobrar",
            "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }
        Resultado<BigDecimal> resultado = multaController.generar(vencido.idPrestamo());
        if (!resultado.exitoso()) {
            JOptionPane.showMessageDialog(this, resultado.mensaje(),
                "No se pudo generar", JOptionPane.WARNING_MESSAGE);
            cargarTablas();
            return;
        }
        JOptionPane.showMessageDialog(this,
            resultado.mensaje() + "\nMonto: " + dinero(resultado.dato()));
        cargarTablas();
    }

    private void pagarMulta() {
        int fila = tablaMultas.getSelectedRow();
        if (fila < 0 || fila >= multas.size()) {
            JOptionPane.showMessageDialog(this, "Seleccione una multa de la tabla.");
            return;
        }
        MultaDetalle multa = multas.get(fila);
        if (multa.pagada()) {
            JOptionPane.showMessageDialog(this, "Esta multa ya fue pagada.");
            return;
        }
        int confirmacion = JOptionPane.showConfirmDialog(this,
            "¿Confirmar el pago de " + dinero(multa.monto()) + "?\n" + multa.estudiante(),
            "Confirmar pago", JOptionPane.YES_NO_OPTION);
        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }
        Resultado<Void> resultado = multaController.pagar(multa.idMulta());
        if (!resultado.exitoso()) {
            JOptionPane.showMessageDialog(this, resultado.mensaje(),
                "No se pudo registrar el pago", JOptionPane.WARNING_MESSAGE);
            cargarTablas();
            return;
        }
        JOptionPane.showMessageDialog(this, resultado.mensaje());
        cargarTablas();
    }

    private String formatear(LocalDate fecha) {
        return fecha == null ? "—" : fecha.format(FECHA);
    }

    private String dinero(BigDecimal monto) {
        return String.format(Locale.US, "S/ %.2f", monto);
    }

    private DefaultTableModel crearModelo(String[] columnas) {
        return new DefaultTableModel(columnas, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    private JTable crearTabla(DefaultTableModel modelo, Color seleccion) {
        JTable tabla = new JTable(modelo);
        tabla.setBackground(new Color(50, 50, 50));
        tabla.setForeground(Color.WHITE);
        tabla.setGridColor(Color.DARK_GRAY);
        tabla.getTableHeader().setBackground(Color.BLACK);
        tabla.getTableHeader().setForeground(Color.WHITE);
        tabla.setSelectionBackground(seleccion);
        tabla.setRowHeight(22);
        return tabla;
    }

    private JButton boton(String texto, Color color) {
        JButton boton = new JButton(texto);
        boton.setBackground(color);
        boton.setForeground(Color.WHITE);
        boton.setFont(new Font("Arial", Font.BOLD, 12));
        boton.setBorder(BorderFactory.createLineBorder(color.darker()));
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setFocusPainted(false);
        return boton;
    }
}
