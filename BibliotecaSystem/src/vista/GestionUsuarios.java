package vista;

import controlador.Resultado;
import controlador.UsuarioController;
import controlador.UsuarioController.DatosUsuario;
import modelo.Rol;
import modelo.Usuario;
import util.SesionActual;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class GestionUsuarios extends JPanel {
    private static final long serialVersionUID = 1L;

    private JTextField txtUsuario;
    private JPasswordField txtContrasena;
    private JComboBox<Rol> cmbRol;
    private JButton btnRegistrar, btnEditar, btnEliminar, btnLimpiar;
    private JTable tabla;
    private DefaultTableModel modeloTabla;
    private final UsuarioController usuarioController = new UsuarioController();
    private List<Usuario> usuarios = List.of();
    private int idUsuarioSeleccionado = -1;

    public GestionUsuarios() {
        initComponents();
        cargarRoles();
        cargarTabla();
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(new Color(40, 40, 40));

        JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBackground(new Color(30, 30, 30));
        panelForm.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.WHITE),
            "Gestión de Usuarios",
            0, 0, new Font("Arial", Font.BOLD, 13), Color.WHITE
        ));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 10, 5, 10);
        g.anchor = GridBagConstraints.WEST;

        g.gridx = 0; g.gridy = 0;
        panelForm.add(label("USUARIO:"), g);
        g.gridx = 1;
        txtUsuario = campo(200);
        panelForm.add(txtUsuario, g);

        g.gridx = 2;
        panelForm.add(label("CONTRASEÑA:"), g);
        g.gridx = 3;
        txtContrasena = new JPasswordField();
        txtContrasena.setPreferredSize(new Dimension(200, 25));
        panelForm.add(txtContrasena, g);

        g.gridx = 0; g.gridy = 1;
        panelForm.add(label("ROL:"), g);
        g.gridx = 1;
        cmbRol = new JComboBox<>();
        cmbRol.setPreferredSize(new Dimension(200, 25));
        panelForm.add(cmbRol, g);

        g.gridx = 2;
        g.gridwidth = 2;
        JLabel ayuda = new JLabel(
            "<html>Al editar, deje la contraseña vacía para conservarla.<br>"
            + "Clic derecho sobre un usuario para ver sus datos.</html>");
        ayuda.setForeground(UITheme.MUTED);
        ayuda.setFont(UITheme.SMALL);
        panelForm.add(ayuda, g);
        g.gridwidth = 1;

        g.gridx = 0; g.gridy = 2;
        g.gridwidth = 4;
        g.anchor = GridBagConstraints.CENTER;
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        panelBotones.setBackground(new Color(30, 30, 30));

        btnRegistrar = boton("REGISTRAR", new Color(0, 128, 0));
        btnEditar    = boton("EDITAR", new Color(184, 134, 11));
        btnEliminar  = boton("ELIMINAR", new Color(178, 34, 34));
        btnLimpiar   = boton("LIMPIAR", new Color(80, 80, 80));

        btnRegistrar.addActionListener(e -> registrarUsuario());
        btnEditar.addActionListener(e -> editarUsuario());
        btnEliminar.addActionListener(e -> eliminarUsuario());
        btnLimpiar.addActionListener(e -> limpiarFormulario());

        panelBotones.add(btnRegistrar);
        panelBotones.add(btnEditar);
        panelBotones.add(btnEliminar);
        panelBotones.add(btnLimpiar);
        panelForm.add(panelBotones, g);

        add(panelForm, BorderLayout.NORTH);

        String[] columnas = {"ID", "Usuario", "Rol"};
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
        tabla.getColumnModel().getColumn(0).setMaxWidth(60);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarDatosDesdeTabla();
            }
        });

        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent evento) {
                mostrarDetalleSiCorresponde(evento);
            }

            @Override
            public void mouseReleased(MouseEvent evento) {
                mostrarDetalleSiCorresponde(evento);
            }
        });

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.getViewport().setBackground(new Color(50, 50, 50));
        add(scroll, BorderLayout.CENTER);
    }

    private void mostrarDetalleSiCorresponde(MouseEvent evento) {
        if (!evento.isPopupTrigger()) {
            return;
        }
        int fila = tabla.rowAtPoint(evento.getPoint());
        if (fila < 0 || fila >= usuarios.size()) {
            return;
        }
        tabla.setRowSelectionInterval(fila, fila);
        if (!SesionActual.esAdministrador()) {
            JOptionPane.showMessageDialog(this,
                "Solo un administrador puede consultar los datos de acceso.",
                "Acceso restringido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Usuario usuario = usuarios.get(fila);
        new DialogoUsuario(
            SwingUtilities.getWindowAncestor(this),
            usuario,
            usuarioController.estudianteVinculado(usuario.getIdUsuario()),
            evento.getLocationOnScreen()
        ).setVisible(true);
    }

    private void cargarRoles() {
        cmbRol.removeAllItems();
        for (Rol rol : usuarioController.listarRoles()) {
            cmbRol.addItem(rol);
        }
    }

    private void cargarTabla() {
        usuarios = usuarioController.listar();
        idUsuarioSeleccionado = -1;
        modeloTabla.setRowCount(0);
        for (Usuario u : usuarios) {
            modeloTabla.addRow(new Object[] {u.getIdUsuario(), u.getUsuario(), u.getRol().getNombre()});
        }
    }

    private void cargarDatosDesdeTabla() {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || fila >= usuarios.size()) {
            return;
        }
        Usuario usuario = usuarios.get(fila);
        idUsuarioSeleccionado = usuario.getIdUsuario();
        txtUsuario.setText(usuario.getUsuario());
        txtContrasena.setText("");
        for (int i = 0; i < cmbRol.getItemCount(); i++) {
            if (cmbRol.getItemAt(i).getIdRol() == usuario.getRol().getIdRol()) {
                cmbRol.setSelectedIndex(i);
                break;
            }
        }
    }

    private void registrarUsuario() {
        Resultado<Void> resultado = usuarioController.registrar(leerFormulario());
        if (!resultado.exitoso()) {
            avisar(resultado.mensaje());
            return;
        }
        JOptionPane.showMessageDialog(this, resultado.mensaje());
        limpiarFormulario();
        cargarTabla();
    }

    private void editarUsuario() {
        if (idUsuarioSeleccionado == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario de la tabla.");
            return;
        }
        Resultado<Void> resultado = usuarioController.editar(idUsuarioSeleccionado, leerFormulario());
        if (!resultado.exitoso()) {
            avisar(resultado.mensaje());
            return;
        }
        JOptionPane.showMessageDialog(this, resultado.mensaje());
        limpiarFormulario();
        cargarTabla();
    }

    private void eliminarUsuario() {
        if (idUsuarioSeleccionado == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario de la tabla.");
            return;
        }
        int confirmacion = JOptionPane.showConfirmDialog(this,
            "¿Desea eliminar este usuario?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }
        Resultado<Void> resultado = usuarioController.eliminar(idUsuarioSeleccionado);
        if (!resultado.exitoso()) {
            avisar(resultado.mensaje());
            return;
        }
        JOptionPane.showMessageDialog(this, resultado.mensaje());
        limpiarFormulario();
        cargarTabla();
    }

    private DatosUsuario leerFormulario() {
        return new DatosUsuario(
            txtUsuario.getText(),
            new String(txtContrasena.getPassword()),
            (Rol) cmbRol.getSelectedItem()
        );
    }

    private void limpiarFormulario() {
        txtUsuario.setText("");
        txtContrasena.setText("");
        if (cmbRol.getItemCount() > 0) {
            cmbRol.setSelectedIndex(0);
        }
        idUsuarioSeleccionado = -1;
        tabla.clearSelection();
    }

    private void avisar(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "No se pudo completar", JOptionPane.WARNING_MESSAGE);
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
