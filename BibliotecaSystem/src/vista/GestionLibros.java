package vista;

import controlador.LibroController;
import controlador.LibroController.DatosLibro;
import controlador.Resultado;
import modelo.Categoria;
import modelo.Libro;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class GestionLibros extends JPanel {
    private static final long serialVersionUID = 1L;

    private JTextField txtTitulo, txtAutor, txtIsbn, txtEditorial, txtAnio, txtStock, txtBuscar;
    private JComboBox<Categoria> cmbCategoria;
    private JButton btnRegistrar, btnEditar, btnEliminar, btnLimpiar, btnBuscar;
    private JLabel lblModoConsulta;
    private JTable tabla;
    private DefaultTableModel modeloTabla;
    private final LibroController libroController = new LibroController();
    private List<Libro> libros = List.of();
    private int idLibroSeleccionado = -1;

    public GestionLibros() {
        initComponents();
        cargarCategorias();
        aplicarPermisos();
        cargarTabla();
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(new Color(40, 40, 40));

        JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBackground(new Color(30, 30, 30));
        panelForm.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.WHITE),
            "Gestión de Libros",
            0, 0, new Font("Arial", Font.BOLD, 13), Color.WHITE
        ));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 10, 5, 10);
        g.anchor = GridBagConstraints.WEST;

        g.gridx = 0; g.gridy = 0;
        panelForm.add(label("TÍTULO:"), g);
        g.gridx = 1;
        txtTitulo = campo(200);
        panelForm.add(txtTitulo, g);
        g.gridx = 2;
        panelForm.add(label("AUTOR:"), g);
        g.gridx = 3;
        txtAutor = campo(200);
        panelForm.add(txtAutor, g);

        g.gridx = 0; g.gridy = 1;
        panelForm.add(label("ISBN:"), g);
        g.gridx = 1;
        txtIsbn = campo(200);
        panelForm.add(txtIsbn, g);
        g.gridx = 2;
        panelForm.add(label("EDITORIAL:"), g);
        g.gridx = 3;
        txtEditorial = campo(200);
        panelForm.add(txtEditorial, g);

        g.gridx = 0; g.gridy = 2;
        panelForm.add(label("AÑO:"), g);
        g.gridx = 1;
        txtAnio = campo(200);
        panelForm.add(txtAnio, g);
        g.gridx = 2;
        panelForm.add(label("STOCK:"), g);
        g.gridx = 3;
        txtStock = campo(200);
        panelForm.add(txtStock, g);

        g.gridx = 0; g.gridy = 3;
        panelForm.add(label("CATEGORÍA:"), g);
        g.gridx = 1;
        cmbCategoria = new JComboBox<>();
        cmbCategoria.setPreferredSize(new Dimension(200, 25));
        cmbCategoria.setBackground(Color.BLACK);
        cmbCategoria.setForeground(Color.WHITE);
        panelForm.add(cmbCategoria, g);
        g.gridx = 2;
        panelForm.add(label("BUSCAR:"), g);
        g.gridx = 3;
        JPanel panelBuscar = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panelBuscar.setBackground(new Color(30, 30, 30));
        txtBuscar = campo(140);
        txtBuscar.addActionListener(e -> buscarLibro());
        btnBuscar = boton("BUSCAR", new Color(70, 130, 180));
        btnBuscar.addActionListener(e -> buscarLibro());
        panelBuscar.add(txtBuscar);
        panelBuscar.add(btnBuscar);
        panelForm.add(panelBuscar, g);

        g.gridx = 0; g.gridy = 4;
        g.gridwidth = 4;
        g.anchor = GridBagConstraints.CENTER;
        lblModoConsulta = new JLabel("Modo consulta: solo un administrador puede modificar el catálogo.");
        lblModoConsulta.setForeground(UITheme.MUTED);
        lblModoConsulta.setFont(UITheme.SMALL);
        panelForm.add(lblModoConsulta, g);

        g.gridy = 5;
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        panelBotones.setBackground(new Color(30, 30, 30));

        btnRegistrar = boton("REGISTRAR", new Color(0, 128, 0));
        btnEditar    = boton("EDITAR", new Color(184, 134, 11));
        btnEliminar  = boton("ELIMINAR", new Color(178, 34, 34));
        btnLimpiar   = boton("LIMPIAR", new Color(80, 80, 80));

        btnRegistrar.addActionListener(e -> registrarLibro());
        btnEditar.addActionListener(e -> editarLibro());
        btnEliminar.addActionListener(e -> eliminarLibro());
        btnLimpiar.addActionListener(e -> limpiarFormulario());

        panelBotones.add(btnRegistrar);
        panelBotones.add(btnEditar);
        panelBotones.add(btnEliminar);
        panelBotones.add(btnLimpiar);
        panelForm.add(panelBotones, g);

        add(panelForm, BorderLayout.NORTH);

        String[] columnas = {"ID", "Título", "Autor", "ISBN", "Editorial", "Año",
                             "Stock Total", "Disponible", "Categoría"};
        modeloTabla = new DefaultTableModel(columnas, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        tabla = new JTable(modeloTabla);
        tabla.setBackground(new Color(50, 50, 50));
        tabla.setForeground(Color.WHITE);
        tabla.setGridColor(Color.DARK_GRAY);
        tabla.getTableHeader().setBackground(Color.BLACK);
        tabla.getTableHeader().setForeground(Color.WHITE);
        tabla.setSelectionBackground(new Color(70, 130, 180));
        tabla.setRowHeight(22);
        tabla.getColumnModel().getColumn(0).setMaxWidth(40);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarDatosDesdeTabla();
            }
        });

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.getViewport().setBackground(new Color(50, 50, 50));
        add(scroll, BorderLayout.CENTER);
    }

    private void aplicarPermisos() {
        boolean edicion = libroController.puedeModificar();
        for (JTextField campo : new JTextField[] {txtTitulo, txtAutor, txtIsbn, txtEditorial, txtAnio, txtStock}) {
            campo.setEditable(edicion);
        }
        cmbCategoria.setEnabled(edicion);
        btnRegistrar.setEnabled(edicion);
        btnEditar.setEnabled(edicion);
        btnEliminar.setEnabled(edicion);
        lblModoConsulta.setVisible(!edicion);
    }

    private void cargarCategorias() {
        cmbCategoria.removeAllItems();
        for (Categoria categoria : libroController.listarCategorias()) {
            cmbCategoria.addItem(categoria);
        }
    }

    private void cargarTabla() {
        llenarTabla(libroController.listar());
    }

    private void buscarLibro() {
        llenarTabla(libroController.buscar(txtBuscar.getText()));
    }

    private void llenarTabla(List<Libro> lista) {
        libros = lista;
        modeloTabla.setRowCount(0);
        for (Libro l : lista) {
            modeloTabla.addRow(new Object[] {
                l.getIdLibro(), l.getTitulo(), l.getAutor(), l.getIsbn(), l.getEditorial(),
                l.getAnioPublicacion(), l.getStockTotal(), l.getStockDisponible(), l.getNombreCategoria()
            });
        }
        idLibroSeleccionado = -1;
    }

    private void cargarDatosDesdeTabla() {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || fila >= libros.size()) {
            return;
        }
        Libro libro = libros.get(fila);
        idLibroSeleccionado = libro.getIdLibro();
        txtTitulo.setText(libro.getTitulo());
        txtAutor.setText(libro.getAutor());
        txtIsbn.setText(texto(libro.getIsbn()));
        txtEditorial.setText(texto(libro.getEditorial()));
        txtAnio.setText(String.valueOf(libro.getAnioPublicacion()));
        txtStock.setText(String.valueOf(libro.getStockTotal()));
        seleccionarCategoria(libro.getIdCategoria());
    }

    private void seleccionarCategoria(int idCategoria) {
        for (int i = 0; i < cmbCategoria.getItemCount(); i++) {
            if (cmbCategoria.getItemAt(i).getIdCategoria() == idCategoria) {
                cmbCategoria.setSelectedIndex(i);
                return;
            }
        }
    }

    private void registrarLibro() {
        Resultado<Void> resultado = libroController.registrar(leerFormulario());
        if (!resultado.exitoso()) {
            avisar(resultado.mensaje());
            return;
        }
        JOptionPane.showMessageDialog(this, resultado.mensaje());
        limpiarFormulario();
        cargarTabla();
    }

    private void editarLibro() {
        if (idLibroSeleccionado == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un libro de la tabla.");
            return;
        }
        Resultado<Void> resultado = libroController.editar(idLibroSeleccionado, leerFormulario());
        if (!resultado.exitoso()) {
            avisar(resultado.mensaje());
            return;
        }
        JOptionPane.showMessageDialog(this, resultado.mensaje());
        limpiarFormulario();
        cargarTabla();
    }

    private void eliminarLibro() {
        if (idLibroSeleccionado == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un libro de la tabla.");
            return;
        }
        int confirmacion = JOptionPane.showConfirmDialog(this,
            "¿Desea eliminar este libro?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }
        Resultado<Void> resultado = libroController.eliminar(idLibroSeleccionado);
        if (!resultado.exitoso()) {
            avisar(resultado.mensaje());
            return;
        }
        JOptionPane.showMessageDialog(this, resultado.mensaje());
        limpiarFormulario();
        cargarTabla();
    }

    private DatosLibro leerFormulario() {
        return new DatosLibro(
            txtTitulo.getText(), txtAutor.getText(), txtIsbn.getText(), txtEditorial.getText(),
            txtAnio.getText(), txtStock.getText(), (Categoria) cmbCategoria.getSelectedItem()
        );
    }

    private void limpiarFormulario() {
        txtTitulo.setText("");
        txtAutor.setText("");
        txtIsbn.setText("");
        txtEditorial.setText("");
        txtAnio.setText("");
        txtStock.setText("");
        txtBuscar.setText("");
        if (cmbCategoria.getItemCount() > 0) {
            cmbCategoria.setSelectedIndex(0);
        }
        idLibroSeleccionado = -1;
        tabla.clearSelection();
    }

    private void avisar(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "No se pudo completar", JOptionPane.WARNING_MESSAGE);
    }

    private String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private JLabel label(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(Color.WHITE);
        etiqueta.setFont(new Font("Arial", Font.PLAIN, 12));
        return etiqueta;
    }

    private JTextField campo(int ancho) {
        JTextField campo = new JTextField();
        campo.setPreferredSize(new Dimension(ancho, 25));
        campo.setBackground(Color.BLACK);
        campo.setForeground(Color.WHITE);
        campo.setCaretColor(Color.WHITE);
        campo.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        return campo;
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
