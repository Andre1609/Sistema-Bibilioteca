package vista;

import dao.EstudianteDAO;
import dao.LibroDAO;
import dao.PrestamoDAO;
import modelo.Estudiante;
import modelo.Libro;
import modelo.Prestamo;
import util.SesionActual;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import servicios.PrestamoService;

public class GestionPrestamos extends JPanel {

    private static final long serialVersionUID = 1L;
    private JTextField txtBuscarEstudiante, txtBuscarLibro;
    private JLabel lblEstudiante, lblLibro, lblStock;
    private JButton btnBuscarEstudiante, btnBuscarLibro;
    private JButton btnRegistrarPrestamo, btnLimpiar;
    private JTable tablaPrestamos;
    private DefaultTableModel modeloTabla;
    private PrestamoDAO prestamoDAO;
    private EstudianteDAO estudianteDAO;
    private LibroDAO libroDAO;
    private Estudiante estudianteSeleccionado = null;
    private Libro libroSeleccionado = null;

    public GestionPrestamos() {
        prestamoDAO = new PrestamoDAO();
        estudianteDAO = new EstudianteDAO();
        libroDAO = new LibroDAO();
        initComponents();
        cargarTabla();
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(new Color(40, 40, 40));

        JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBackground(new Color(30, 30, 30));
        panelForm.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.WHITE),
            "Registro de Préstamo",
            0, 0, new Font("Arial", Font.BOLD, 13), Color.WHITE
        ));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 10, 5, 10);
        g.anchor = GridBagConstraints.WEST;

        g.gridx = 0; g.gridy = 0;
        panelForm.add(label("ESTUDIANTE:"), g);
        g.gridx = 1;
        JPanel panelEst = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panelEst.setBackground(new Color(30, 30, 30));
        txtBuscarEstudiante = campo(120);
        btnBuscarEstudiante = boton("BUSCAR", new Color(70, 130, 180));
        btnBuscarEstudiante.addActionListener(e -> buscarEstudiante());
        panelEst.add(txtBuscarEstudiante);
        panelEst.add(btnBuscarEstudiante);
        panelForm.add(panelEst, g);

        g.gridx = 2;
        panelForm.add(label("SELECCIONADO:"), g);
        g.gridx = 3;
        lblEstudiante = new JLabel("Ninguno");
        lblEstudiante.setForeground(new Color(100, 200, 100));
        lblEstudiante.setFont(new Font("Arial", Font.BOLD, 12));
        panelForm.add(lblEstudiante, g);

        g.gridx = 0; g.gridy = 1;
        panelForm.add(label("LIBRO:"), g);
        g.gridx = 1;
        JPanel panelLib = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panelLib.setBackground(new Color(30, 30, 30));
        txtBuscarLibro = campo(120);
        btnBuscarLibro = boton("BUSCAR", new Color(70, 130, 180));
        btnBuscarLibro.addActionListener(e -> buscarLibro());
        panelLib.add(txtBuscarLibro);
        panelLib.add(btnBuscarLibro);
        panelForm.add(panelLib, g);

        g.gridx = 2;
        panelForm.add(label("SELECCIONADO:"), g);
        g.gridx = 3;
        lblLibro = new JLabel("Ninguno");
        lblLibro.setForeground(new Color(100, 200, 100));
        lblLibro.setFont(new Font("Arial", Font.BOLD, 12));
        panelForm.add(lblLibro, g);

        g.gridx = 0; g.gridy = 2;
        panelForm.add(label("STOCK DISPONIBLE:"), g);
        g.gridx = 1;
        lblStock = new JLabel("-");
        lblStock.setForeground(Color.YELLOW);
        lblStock.setFont(new Font("Arial", Font.BOLD, 12));
        panelForm.add(lblStock, g);

        g.gridx = 0; g.gridy = 3;
        g.gridwidth = 4;
        g.anchor = GridBagConstraints.CENTER;
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        panelBotones.setBackground(new Color(30, 30, 30));

        btnRegistrarPrestamo = boton("REGISTRAR PRÉSTAMO", new Color(0, 128, 0));
        btnLimpiar           = boton("LIMPIAR", new Color(80, 80, 80));

        btnRegistrarPrestamo.addActionListener(e -> registrarPrestamo());
        btnLimpiar.addActionListener(e -> limpiarFormulario());

        panelBotones.add(btnRegistrarPrestamo);
        panelBotones.add(btnLimpiar);
        JButton btnActualizar = boton("ACTUALIZAR", new Color(70, 130, 180));
        btnActualizar.addActionListener(e -> cargarTabla());
        panelBotones.add(btnActualizar);
        panelForm.add(panelBotones, g);

        add(panelForm, BorderLayout.NORTH);

        String[] columnas = {"ID", "Estudiante", "Código", "Fecha Préstamo", "Fecha Vencimiento", "Estado"};
        modeloTabla = new DefaultTableModel(columnas, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };

        tablaPrestamos = new JTable(modeloTabla);
        tablaPrestamos.setBackground(new Color(50, 50, 50));
        tablaPrestamos.setForeground(Color.WHITE);
        tablaPrestamos.setGridColor(Color.DARK_GRAY);
        tablaPrestamos.getTableHeader().setBackground(Color.BLACK);
        tablaPrestamos.getTableHeader().setForeground(Color.WHITE);
        tablaPrestamos.setSelectionBackground(new Color(70, 130, 180));
        tablaPrestamos.setRowHeight(22);
        tablaPrestamos.getColumnModel().getColumn(0).setMaxWidth(40);
        tablaPrestamos.getColumnModel().getColumn(5).setCellRenderer(new EstadoPrestamo.Renderer());

        JScrollPane scroll = new JScrollPane(tablaPrestamos);
        scroll.getViewport().setBackground(new Color(50, 50, 50));
        scroll.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.WHITE),
            "Préstamos Activos",
            0, 0, new Font("Arial", Font.BOLD, 12), Color.WHITE
        ));
        add(scroll, BorderLayout.CENTER);
    }

    private void buscarEstudiante() {
        String criterio = txtBuscarEstudiante.getText().trim();
        if (criterio.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese el código o nombre del estudiante.");
            return;
        }
        ArrayList<Estudiante> lista = estudianteDAO.buscarEstudiantes(criterio);
        if (lista.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No se encontró ningún estudiante.");
            return;
        }
        if (lista.size() == 1) {
            estudianteSeleccionado = lista.get(0);
            lblEstudiante.setText(estudianteSeleccionado.getNombres() + " " +
                                  estudianteSeleccionado.getApellidos() +
                                  " [" + estudianteSeleccionado.getCodigo() + "]");
        } else {
            String[] opciones = new String[lista.size()];
            for (int i = 0; i < lista.size(); i++) {
                opciones[i] = lista.get(i).getNombres() + " " +
                              lista.get(i).getApellidos() +
                              " - " + lista.get(i).getCodigo();
            }
            String seleccion = (String) JOptionPane.showInputDialog(this,
                "Seleccione el estudiante:", "Resultados",
                JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]);
            if (seleccion != null) {
                int idx = java.util.Arrays.asList(opciones).indexOf(seleccion);
                estudianteSeleccionado = lista.get(idx);
                lblEstudiante.setText(estudianteSeleccionado.getNombres() + " " +
                                      estudianteSeleccionado.getApellidos() +
                                      " [" + estudianteSeleccionado.getCodigo() + "]");
            }
        }
    }

    private void buscarLibro() {
        String criterio = txtBuscarLibro.getText().trim();
        if (criterio.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese el título o autor del libro.");
            return;
        }
        ArrayList<Libro> lista = libroDAO.buscarLibros(criterio);
        if (lista.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No se encontró ningún libro.");
            return;
        }
        String[] opciones = new String[lista.size()];
        for (int i = 0; i < lista.size(); i++) {
            Libro l = lista.get(i);
            opciones[i] = l.getTitulo() + " - " + l.getAutor() + " (disp. " + l.getStockDisponible() + ")";
        }
        String seleccion = (String) JOptionPane.showInputDialog(this,
            "Seleccione el libro:", "Resultados",
            JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]);
        if (seleccion != null) {
            int idx = java.util.Arrays.asList(opciones).indexOf(seleccion);
            libroSeleccionado = lista.get(idx);
            lblLibro.setText(libroSeleccionado.getTitulo());
            lblStock.setText(String.valueOf(libroSeleccionado.getStockDisponible()));
        }
    }

    private void registrarPrestamo() {
        if (estudianteSeleccionado == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un estudiante.");
            return;
        }
        if (libroSeleccionado == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un libro.");
            return;
        }
        controlador.Resultado<LocalDate> resultado = new controlador.PrestamoController().solicitar(
            SesionActual.getUsuario().getIdUsuario(),
            estudianteSeleccionado.getIdEstudiante(),
            libroSeleccionado.getIdLibro()
        );
        if (!resultado.exitoso()) {
            JOptionPane.showMessageDialog(this, resultado.mensaje(),
                "Préstamo no permitido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        JOptionPane.showMessageDialog(this,
            resultado.mensaje() + "\nVence el: " + resultado.dato().format(fmt));
        limpiarFormulario();
        cargarTabla();
    }

    private void cargarTabla() {
        modeloTabla.setRowCount(0);
        ArrayList<Prestamo> lista = prestamoDAO.listarPrestamosActivos();
        java.time.format.DateTimeFormatter fmt = 
            java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (Prestamo p : lista) {
            modeloTabla.addRow(new Object[]{
                p.getIdPrestamo(),
                p.getNombreEstudiante(),
                p.getCodigoEstudiante(),
                p.getFechaPrestamo().toLocalDate().format(fmt),
                p.getFechaVencimiento().toLocalDate().format(fmt),
                EstadoPrestamo.describir(p.getEstado(), p.getFechaVencimiento().toLocalDate())
            });
        }
    }

    private void limpiarFormulario() {
        txtBuscarEstudiante.setText("");
        txtBuscarLibro.setText("");
        lblEstudiante.setText("Ninguno");
        lblLibro.setText("Ninguno");
        lblStock.setText("-");
        estudianteSeleccionado = null;
        libroSeleccionado = null;
        tablaPrestamos.clearSelection();
    }

    private JLabel label(String texto) {
        JLabel l = new JLabel(texto);
        l.setForeground(Color.WHITE);
        l.setFont(new Font("Arial", Font.PLAIN, 12));
        return l;
    }

    private JTextField campo(int ancho) {
        JTextField t = new JTextField();
        t.setPreferredSize(new Dimension(ancho, 25));
        t.setBackground(Color.BLACK);
        t.setForeground(Color.WHITE);
        t.setCaretColor(Color.WHITE);
        t.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        return t;
    }

    private JButton boton(String texto, Color color) {
        JButton b = new JButton(texto);
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Arial", Font.BOLD, 12));
        b.setBorder(BorderFactory.createLineBorder(color.darker()));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFocusPainted(false);
        return b;
    }
}
