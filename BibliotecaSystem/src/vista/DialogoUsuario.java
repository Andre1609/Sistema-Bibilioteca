package vista;

import controlador.Resultado;
import controlador.UsuarioController;
import modelo.Usuario;


import javax.swing.*;
import java.awt.*;

public class DialogoUsuario extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final String OCULTA = "••••••••";
    private static final int SEGUNDOS_VISIBLE = 10;

    private final UsuarioController usuarioController = new UsuarioController();
    private final Usuario usuario;
    private final JLabel lblContrasena = new JLabel(OCULTA);
    private final JButton btnMostrar = new JButton("Mostrar contraseña");
    private final Timer temporizador;
    private boolean contrasenaVisible;

    public DialogoUsuario(Window dueno, Usuario usuario, String estudiante, Point ubicacion) {
        super(dueno, "Datos del usuario", ModalityType.APPLICATION_MODAL);
        this.usuario = usuario;
        temporizador = new Timer(SEGUNDOS_VISIBLE * 1000, e -> ocultarContrasena());
        temporizador.setRepeats(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        construir(estudiante);
        pack();
        setResizable(false);
        ubicar(ubicacion);
    }

    private void construir(String estudiante) {
        JPanel contenido = new JPanel(new GridBagLayout());
        contenido.setBackground(UITheme.SURFACE);
        contenido.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 0, 5, 18);
        g.anchor = GridBagConstraints.WEST;

        agregarFila(contenido, g, 0, "ID", String.valueOf(usuario.getIdUsuario()));
        agregarFila(contenido, g, 1, "USUARIO", usuario.getUsuario());
        agregarFila(contenido, g, 2, "ROL", usuario.getRol().getNombre());
        agregarFila(contenido, g, 3, "ESTADO", usuario.isEstado() ? "Activo" : "Inactivo");
        agregarFila(contenido, g, 4, "ESTUDIANTE", estudiante);

        g.gridy = 5;
        g.gridx = 0;
        contenido.add(crearEtiqueta("CONTRASEÑA"), g);
        g.gridx = 1;
        lblContrasena.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
        lblContrasena.setForeground(UITheme.INK);
        contenido.add(lblContrasena, g);

        g.gridy = 6;
        g.gridx = 0;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(16, 0, 0, 0);
        btnMostrar.setBackground(UITheme.OVERDUE_TEXT);
        btnMostrar.setForeground(Color.WHITE);
        btnMostrar.setOpaque(true);
        btnMostrar.setContentAreaFilled(true);
        btnMostrar.setFocusPainted(false);
        btnMostrar.setFont(UITheme.SMALL.deriveFont(Font.BOLD));
        btnMostrar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnMostrar.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnMostrar.addActionListener(e -> alternarContrasena());
        contenido.add(btnMostrar, g);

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

    private void alternarContrasena() {
        Resultado<String> resultado = usuarioController.consultarContrasena(usuario);
        if (!resultado.exitoso()) {
            lblContrasena.setText("No disponible");
            return;
        }
        lblContrasena.setText(resultado.dato());
        btnMostrar.setText("Ocultar contraseña");
        contrasenaVisible = true;
        temporizador.restart();
        pack();
    }

    private void ocultarContrasena() {
        temporizador.stop();
        lblContrasena.setText(OCULTA);
        btnMostrar.setText("Mostrar contraseña");
        contrasenaVisible = false;
        pack();
    }

    private void ubicar(Point punto) {
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int x = Math.min(punto.x, pantalla.x + pantalla.width - getWidth());
        int y = Math.min(punto.y, pantalla.y + pantalla.height - getHeight());
        setLocation(Math.max(x, pantalla.x), Math.max(y, pantalla.y));
    }

    @Override
    public void dispose() {
        temporizador.stop();
        super.dispose();
    }
}
