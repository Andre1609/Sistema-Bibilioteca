package vista;

import modelo.Estudiante;
import modelo.Usuario;
import servicios.CuentaEstudianteService;
import servicios.CuentaEstudianteService.Credencial;
import util.SesionActual;
import util.PoliticaContrasena;
import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import servicios.AuditoriaService;
public class DialogoAcceso extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final String OCULTA = "••••••••";
    private static final int SEGUNDOS_VISIBLE = 20;

    private final CuentaEstudianteService servicio = new CuentaEstudianteService();
    private final Estudiante estudiante;
    private final boolean esAdministrador;
    private final JLabel lblUsuario = new JLabel();
    private final JLabel lblContrasena = new JLabel(OCULTA);
    private final JLabel lblAviso = new JLabel(" ");
    private final JButton btnMostrar = new JButton("Mostrar contraseña");
    private final JButton btnAsignar = new JButton();
    private final JButton btnGenerar = new JButton("Generar contraseña automática");
    private final JButton btnCopiar = new JButton("Copiar acceso");
    private final Timer temporizador;
    private Usuario cuenta;
    private boolean contrasenaVisible;

    public DialogoAcceso(Window dueno, Estudiante estudiante, boolean esAdministrador, Credencial inicial) {
        super(dueno, "Acceso del estudiante", ModalityType.APPLICATION_MODAL);
        this.estudiante = estudiante;
        this.esAdministrador = esAdministrador;
        temporizador = new Timer(SEGUNDOS_VISIBLE * 1000, e -> ocultar());
        temporizador.setRepeats(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        construir();
        cargarCuenta();
        if (inicial != null) {
            mostrarCredencial(inicial);
        }
        pack();
        setResizable(false);
        setLocationRelativeTo(dueno);
    }

    private void construir() {
        JPanel contenido = new JPanel(new GridBagLayout());
        contenido.setBackground(UITheme.SURFACE);
        contenido.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 0, 5, 18);
        g.anchor = GridBagConstraints.WEST;

        agregarFila(contenido, g, 0, "ESTUDIANTE",
            estudiante.getNombres() + " " + estudiante.getApellidos());
        agregarFila(contenido, g, 1, "CÓDIGO", estudiante.getCodigo());

        g.gridy = 2;
        g.gridx = 0;
        contenido.add(crearEtiqueta("USUARIO"), g);
        g.gridx = 1;
        lblUsuario.setFont(UITheme.BODY.deriveFont(Font.BOLD));
        lblUsuario.setForeground(UITheme.INK);
        contenido.add(lblUsuario, g);

        g.gridy = 3;
        g.gridx = 0;
        contenido.add(crearEtiqueta("CONTRASEÑA"), g);
        g.gridx = 1;
        lblContrasena.setFont(new Font(Font.MONOSPACED, Font.BOLD, 15));
        lblContrasena.setForeground(UITheme.INK);
        contenido.add(lblContrasena, g);

        g.gridy = 4;
        g.gridx = 0;
        g.gridwidth = 2;
        g.insets = new Insets(8, 0, 4, 0);
        lblAviso.setFont(UITheme.SMALL);
        lblAviso.setForeground(UITheme.MUTED);
        contenido.add(lblAviso, g);

        JPanel botones = new JPanel(new GridLayout(0, 1, 0, 8));
        botones.setOpaque(false);

        estilizar(btnMostrar, UITheme.OVERDUE_TEXT);
        btnMostrar.addActionListener(e -> alternarContrasena());
        if (esAdministrador) {
            botones.add(btnMostrar);
        }

        estilizar(btnAsignar, new Color(34, 112, 72));
        btnAsignar.addActionListener(e -> asignar());
        botones.add(btnAsignar);

        estilizar(btnGenerar, UITheme.NAVY);
        btnGenerar.addActionListener(e -> generar());
        botones.add(btnGenerar);

        estilizar(btnCopiar, UITheme.MUTED);
        btnCopiar.addActionListener(e -> copiar());
        botones.add(btnCopiar);

        g.gridy = 5;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(12, 0, 0, 0);
        contenido.add(botones, g);

        setContentPane(contenido);
    }

    private void agregarFila(JPanel panel, GridBagConstraints g, int fila, String titulo, String valor) {
        g.gridy = fila;
        g.gridx = 0;
        panel.add(crearEtiqueta(titulo), g);
        g.gridx = 1;
        JLabel texto = new JLabel(valor == null ? "" : valor);
        texto.setFont(UITheme.BODY);
        texto.setForeground(UITheme.INK);
        panel.add(texto, g);
    }

    private JLabel crearEtiqueta(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(UITheme.LABEL);
        etiqueta.setForeground(UITheme.MUTED);
        return etiqueta;
    }

    private void estilizar(JButton boton, Color fondo) {
        boton.setBackground(fondo);
        boton.setForeground(Color.WHITE);
        boton.setOpaque(true);
        boton.setContentAreaFilled(true);
        boton.setFocusPainted(false);
        boton.setFont(UITheme.SMALL.deriveFont(Font.BOLD));
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
    }

    private void cargarCuenta() {
        cuenta = servicio.obtenerCuenta(estudiante.getIdEstudiante());
        lblUsuario.setText(cuenta == null ? "Sin cuenta" : cuenta.getUsuario());
        btnAsignar.setText(cuenta == null
            ? "Crear acceso con contraseña elegida"
            : "Cambiar a contraseña elegida");
        btnMostrar.setEnabled(cuenta != null);
        ocultar();
    }

    private void alternarContrasena() {
        if (contrasenaVisible) {
            ocultar();
            return;
        }
        String contrasena = servicio.consultarContrasena(cuenta);
        if (contrasena == null) {
            aviso("No se pudo recuperar la contraseña.");
            return;
        }
        mostrar(contrasena, "La contraseña se ocultará en " + SEGUNDOS_VISIBLE + " segundos.");
    }

    private void asignar() {
        JPasswordField clave = new JPasswordField(18);
        JPasswordField repetir = new JPasswordField(18);
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.add(new JLabel("<html><div style='width:320px'>"
                + PoliticaContrasena.REQUISITOS + "</div></html>"));
        panel.add(clave);
        panel.add(new JLabel("Repetir contraseña:"));
        panel.add(repetir);

        int respuesta = JOptionPane.showConfirmDialog(this, panel, "Asignar contraseña",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (respuesta != JOptionPane.OK_OPTION) {
            return;
        }
        String primera = new String(clave.getPassword());
        String segunda = new String(repetir.getPassword());
        String error = servicio.validarContrasena(primera);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Contraseña no válida",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!primera.equals(segunda)) {
            JOptionPane.showMessageDialog(this, "Las contraseñas no coinciden.",
                "Contraseña no válida", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Credencial credencial = servicio.asignarAcceso(estudiante, primera);
        if (credencial == null) {
            JOptionPane.showMessageDialog(this, "No se pudo asignar la contraseña.",
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        cargarCuenta();
        aviso("Contraseña asignada correctamente.");
    }

    private void generar() {
        if (cuenta != null) {
            int respuesta = JOptionPane.showConfirmDialog(this,
                "Se generará una nueva contraseña y la anterior dejará de funcionar.\n¿Desea continuar?",
                "Generar nueva contraseña", JOptionPane.YES_NO_OPTION);
            if (respuesta != JOptionPane.YES_OPTION) {
                return;
            }
        }
        Credencial credencial = servicio.generarAcceso(estudiante);
        if (credencial == null) {
            JOptionPane.showMessageDialog(this, "No se pudo generar el acceso.",
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        cargarCuenta();
        mostrarCredencial(credencial);
    }

    private void mostrarCredencial(Credencial credencial) {
        lblUsuario.setText(credencial.usuario());
        mostrar(credencial.contrasena(),
            "Entregue estos datos al estudiante. Se ocultarán en " + SEGUNDOS_VISIBLE + " segundos.");
    }

    private void mostrar(String contrasena, String mensaje) {
        lblContrasena.setText(contrasena);
        contrasenaVisible = true;
        btnMostrar.setText("Ocultar contraseña");
        btnCopiar.setEnabled(true);
        aviso(mensaje);
        temporizador.restart();
        pack();
    }

    private void ocultar() {
        temporizador.stop();
        lblContrasena.setText(OCULTA);
        contrasenaVisible = false;
        btnMostrar.setText("Mostrar contraseña");
        btnCopiar.setEnabled(false);
        aviso(" ");
        pack();
    }

    private void copiar() {
        String texto = "Usuario: " + lblUsuario.getText() + "\nContraseña: " + lblContrasena.getText();
        Toolkit.getDefaultToolkit().getSystemClipboard()
            .setContents(new StringSelection(texto), null);
        aviso("Acceso copiado al portapapeles.");
    }

    private void aviso(String texto) {
        lblAviso.setText("<html><div style='width:270px'>" + texto + "</div></html>");
    }

    @Override
    public void dispose() {
        temporizador.stop();
        super.dispose();
    }
}
