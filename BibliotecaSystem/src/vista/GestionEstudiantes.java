package vista;

import controlador.EstudianteController;
import controlador.EstudianteController.DatosEstudiante;
import controlador.Resultado;
import modelo.Estudiante;
import util.SesionActual;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class GestionEstudiantes extends JPanel {
    private static final long serialVersionUID = 1L;

    private JTextField txtCodigo, txtNombres, txtApellidos, txtCarrera, txtCorreo, txtTelefono, txtBuscar;
    private JButton btnRegistrar, btnEditar, btnEliminar, btnAcceso, btnLimpiar, btnBuscar;
    private JTable tabla;
    private DefaultTableModel modeloTabla;
    private final EstudianteController estudianteController = new EstudianteController();
    private List<Estudiante> estudiantes = List.of();
    private int idEstudianteSeleccionado = -1;

    public GestionEstudiantes() {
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
            "Gestión de Estudiantes",
            0, 0, new Font("Arial", Font.BOLD, 13), Color.WHITE
        ));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 10, 5, 10);
        g.anchor = GridBagConstraints.WEST;

        g.gridx = 0; g.gridy = 0;
        panelForm.add(label("CÓDIGO:"), g);
        g.gridx = 1;
        txtCodigo = campo(200);
        panelForm.add(txtCodigo, g);
        g.gridx = 2;
        panelForm.add(label("NOMBRES:"), g);
        g.gridx = 3;
        txtNombres = campo(200);
        panelForm.add(txtNombres, g);

        g.gridx = 0; g.gridy = 1;
        panelForm.add(label("APELLIDOS:"), g);
        g.gridx = 1;
        txtApellidos = campo(200);
        panelForm.add(txtApellidos, g);
        g.gridx = 2;
        panelForm.add(label("CARRERA:"), g);
        g.gridx = 3;
        txtCarrera = campo(200);
        panelForm.add(txtCarrera, g);

        g.gridx = 0; g.gridy = 2;
        panelForm.add(label("CORREO:"), g);
        g.gridx = 1;
        txtCorreo = campo(200);
        panelForm.add(txtCorreo, g);
        g.gridx = 2;
        panelForm.add(label("TELÉFONO:"), g);
        g.gridx = 3;
        txtTelefono = campo(200);
        panelForm.add(txtTelefono, g);

        g.gridx = 0; g.gridy = 3;
        panelForm.add(label("BUSCAR:"), g);
        g.gridx = 1;
        JPanel panelBuscar = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panelBuscar.setBackground(new Color(30, 30, 30));
        txtBuscar = campo(140);
        txtBuscar.addActionListener(e -> buscarEstudiante());
        btnBuscar = boton("BUSCAR", new Color(70, 130, 180));
        btnBuscar.addActionListener(e -> buscarEstudiante());
        panelBuscar.add(txtBuscar);
        panelBuscar.add(btnBuscar);
        panelForm.add(panelBuscar, g);

        g.gridx = 2;
        g.gridwidth = 2;
        JLabel ayuda = new JLabel(
            "<html>Al registrar un estudiante se abre el cuadro de acceso:<br>"
            + "usuario = código, con la contraseña que él elija o una automática.</html>");
        ayuda.setForeground(UITheme.MUTED);
        ayuda.setFont(UITheme.SMALL);
        panelForm.add(ayuda, g);
        g.gridwidth = 1;

        g.gridx = 0; g.gridy = 4;
        g.gridwidth = 4;
        g.anchor = GridBagConstraints.CENTER;
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        panelBotones.setBackground(new Color(30, 30, 30));

        btnRegistrar = boton("REGISTRAR", new Color(0, 128, 0));
        btnEditar    = boton("EDITAR", new Color(184, 134, 11));
        btnEliminar  = boton("ELIMINAR", new Color(178, 34, 34));
        btnAcceso    = boton("ACCESO", new Color(70, 130, 180));
        btnLimpiar   = boton("LIMPIAR", new Color(80, 80, 80));

        btnRegistrar.addActionListener(e -> registrarEstudiante());
        btnEditar.addActionListener(e -> editarEstudiante());
        btnEliminar.addActionListener(e -> eliminarEstudiante());
        btnAcceso.addActionListener(e -> abrirAccesoSeleccionado());
        btnLimpiar.addActionListener(e -> limpiarFormulario());

        panelBotones.add(btnRegistrar);
        panelBotones.add(btnEditar);
        panelBotones.add(btnEliminar);
        panelBotones.add(btnAcceso);
        panelBotones.add(btnLimpiar);
        panelForm.add(panelBotones, g);

        add(panelForm, BorderLayout.NORTH);

        String[] columnas = {"ID", "Código", "Nombres", "Apellidos", "Carrera", "Correo", "Teléfono"};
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

    private void cargarTabla() {
        llenarTabla(estudianteController.listar());
    }

    private void buscarEstudiante() {
        llenarTabla(estudianteController.buscar(txtBuscar.getText()));
    }

    private void llenarTabla(List<Estudiante> lista) {
        estudiantes = lista;
        modeloTabla.setRowCount(0);
        for (Estudiante e : lista) {
            modeloTabla.addRow(new Object[] {
                e.getIdEstudiante(), e.getCodigo(), e.getNombres(),
                e.getApellidos(), e.getCarrera(), e.getCorreo(), e.getTelefono()
            });
        }
        idEstudianteSeleccionado = -1;
    }

    private void cargarDatosDesdeTabla() {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || fila >= estudiantes.size()) {
            return;
        }
        Estudiante e = estudiantes.get(fila);
        idEstudianteSeleccionado = e.getIdEstudiante();
        txtCodigo.setText(texto(e.getCodigo()));
        txtNombres.setText(texto(e.getNombres()));
        txtApellidos.setText(texto(e.getApellidos()));
        txtCarrera.setText(texto(e.getCarrera()));
        txtCorreo.setText(texto(e.getCorreo()));
        txtTelefono.setText(texto(e.getTelefono()));
    }

    private void registrarEstudiante() {
        Resultado<Estudiante> resultado = estudianteController.registrar(leerFormulario());
        if (!resultado.exitoso()) {
            avisar(resultado.mensaje());
            return;
        }
        limpiarFormulario();
        cargarTabla();
        if (resultado.dato() == null) {
            return;
        }
        JOptionPane.showMessageDialog(this,
        		"Estudiante registrado. A continuación cree su acceso:\n"
        	            + "asigne la contraseña que elija el estudiante o genere una automática.\n"
        	            + "También puede cerrar este paso: el estudiante podrá activar su cuenta\n"
        	            + "desde el inicio de sesión con su código y correo institucional.",
        	            "Estudiante registrado", JOptionPane.INFORMATION_MESSAGE);
        abrirAcceso(resultado.dato());
    }

    private void editarEstudiante() {
        if (idEstudianteSeleccionado == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un estudiante de la tabla.");
            return;
        }
        Resultado<Void> resultado = estudianteController.editar(idEstudianteSeleccionado, leerFormulario());
        if (!resultado.exitoso()) {
            avisar(resultado.mensaje());
            return;
        }
        JOptionPane.showMessageDialog(this, resultado.mensaje());
        limpiarFormulario();
        cargarTabla();
    }

    private void eliminarEstudiante() {
        if (idEstudianteSeleccionado == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un estudiante de la tabla.");
            return;
        }
        int id = idEstudianteSeleccionado;
        String bloqueo = estudianteController.motivoBloqueoBaja(id);
        if (bloqueo != null) {
            JOptionPane.showMessageDialog(this, bloqueo,
                "No se puede eliminar", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirmacion = JOptionPane.showConfirmDialog(this,
            "¿Desea eliminar este estudiante?\nSu acceso al sistema también se desactivará.",
            "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }
        Resultado<Void> resultado = estudianteController.eliminar(id);
        if (!resultado.exitoso()) {
            avisar(resultado.mensaje());
            return;
        }
        JOptionPane.showMessageDialog(this, resultado.mensaje());
        limpiarFormulario();
        cargarTabla();
    }

    private void abrirAccesoSeleccionado() {
        for (Estudiante e : estudiantes) {
            if (e.getIdEstudiante() == idEstudianteSeleccionado) {
                abrirAcceso(e);
                return;
            }
        }
        JOptionPane.showMessageDialog(this, "Seleccione un estudiante de la tabla.");
    }

    private void abrirAcceso(Estudiante estudiante) {
        new DialogoAcceso(
            SwingUtilities.getWindowAncestor(this),
            estudiante,
            SesionActual.esAdministrador(),
            null
        ).setVisible(true);
    }

    private DatosEstudiante leerFormulario() {
        return new DatosEstudiante(
            txtCodigo.getText(), txtNombres.getText(), txtApellidos.getText(),
            txtCarrera.getText(), txtCorreo.getText(), txtTelefono.getText()
        );
    }

    private void limpiarFormulario() {
        txtCodigo.setText("");
        txtNombres.setText("");
        txtApellidos.setText("");
        txtCarrera.setText("");
        txtCorreo.setText("");
        txtTelefono.setText("");
        txtBuscar.setText("");
        idEstudianteSeleccionado = -1;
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