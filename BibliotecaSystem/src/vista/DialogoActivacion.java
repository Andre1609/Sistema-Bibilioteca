package vista;

import controlador.ActivacionController;
import controlador.Resultado;
import util.PoliticaContrasena;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.Border;
import javax.swing.text.JTextComponent;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

public class DialogoActivacion extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final int ANCHO_CAMPO = 340;

    private final ActivacionController controlador = new ActivacionController();
    private final JTextField txtCodigo = new JTextField();
    private final JTextField txtCorreo = new JTextField();
    private final JPasswordField txtContrasena = new JPasswordField();
    private final JPasswordField txtRepetir = new JPasswordField();
    private final JLabel lblMensaje = new JLabel(" ");
    private final JButton btnActivar = new JButton("Activar cuenta");
    private String codigoActivado;

    public DialogoActivacion(Window dueno) {
        super(dueno, "Activar cuenta", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        construir();
        pack();
        setResizable(false);
        setLocationRelativeTo(dueno);
    }

    public String getCodigoActivado() {
        return codigoActivado;
    }

    private void construir() {
        JPanel contenido = new JPanel();
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        contenido.setBackground(UITheme.SURFACE);
        contenido.setBorder(BorderFactory.createEmptyBorder(26, 30, 24, 30));

        JLabel titulo = new JLabel("Activar cuenta");
        titulo.setFont(UITheme.HEADING.deriveFont(22f));
        titulo.setForeground(UITheme.INK);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        contenido.add(titulo);
        contenido.add(javax.swing.Box.createVerticalStrut(4));

        JLabel subtitulo = new JLabel("Para estudiantes registrados en la biblioteca");
        subtitulo.setFont(UITheme.SMALL);
        subtitulo.setForeground(UITheme.MUTED);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        contenido.add(subtitulo);
        contenido.add(javax.swing.Box.createVerticalStrut(20));

        agregarCampo(contenido, "CÓDIGO DE ESTUDIANTE", txtCodigo);
        agregarCampo(contenido, "CORREO INSTITUCIONAL", txtCorreo);
        agregarCampo(contenido, "NUEVA CONTRASEÑA", txtContrasena);
        agregarCampo(contenido, "REPETIR CONTRASEÑA", txtRepetir);

        JLabel requisitos = new JLabel("<html><div style='width:" + ANCHO_CAMPO + "px'>"
            + PoliticaContrasena.REQUISITOS + "</div></html>");
        requisitos.setFont(UITheme.SMALL);
        requisitos.setForeground(UITheme.MUTED);
        requisitos.setAlignmentX(Component.LEFT_ALIGNMENT);
        contenido.add(requisitos);
        contenido.add(javax.swing.Box.createVerticalStrut(10));

        lblMensaje.setFont(UITheme.SMALL);
        lblMensaje.setForeground(UITheme.ERROR_TEXT);
        lblMensaje.setAlignmentX(Component.LEFT_ALIGNMENT);
        contenido.add(lblMensaje);
        contenido.add(javax.swing.Box.createVerticalStrut(14));

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.setMaximumSize(new Dimension(ANCHO_CAMPO + 2, 44));
        JButton btnCancelar = new JButton("Cancelar");
        estilizarBoton(btnCancelar, UITheme.SURFACE, UITheme.INK, true);
        btnCancelar.addActionListener(e -> dispose());
        estilizarBoton(btnActivar, UITheme.NAVY, Color.WHITE, false);
        btnActivar.addActionListener(e -> activar());
        botones.add(btnCancelar);
        botones.add(btnActivar);
        contenido.add(botones);

        setContentPane(contenido);
        getRootPane().setDefaultButton(btnActivar);
        getRootPane().registerKeyboardAction(e -> dispose(),
            KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void agregarCampo(JPanel panel, String titulo, JTextComponent campo) {
        JLabel etiqueta = new JLabel(titulo);
        etiqueta.setFont(UITheme.LABEL);
        etiqueta.setForeground(UITheme.MUTED);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(etiqueta);
        panel.add(javax.swing.Box.createVerticalStrut(5));

        campo.setFont(UITheme.BODY);
        campo.setForeground(UITheme.INK);
        campo.setCaretColor(UITheme.INK);
        campo.setBackground(UITheme.SURFACE);
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setPreferredSize(new Dimension(ANCHO_CAMPO, 38));
        campo.setMaximumSize(new Dimension(ANCHO_CAMPO, 38));
        campo.setBorder(bordeCampo(UITheme.BORDER));
        campo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent evento) {
                campo.setBorder(bordeCampo(UITheme.NAVY));
            }

            @Override
            public void focusLost(FocusEvent evento) {
                campo.setBorder(bordeCampo(UITheme.BORDER));
            }
        });
        panel.add(campo);
        panel.add(javax.swing.Box.createVerticalStrut(14));
    }

    private Border bordeCampo(Color color) {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color, 1),
            BorderFactory.createEmptyBorder(0, 10, 0, 10)
        );
    }

    private void estilizarBoton(JButton boton, Color fondo, Color texto, boolean contorno) {
        boton.setBackground(fondo);
        boton.setForeground(texto);
        boton.setOpaque(true);
        boton.setContentAreaFilled(true);
        boton.setFocusPainted(false);
        boton.setFont(UITheme.SMALL.deriveFont(Font.BOLD));
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Border interior = BorderFactory.createEmptyBorder(10, 20, 10, 20);
        boton.setBorder(contorno
            ? BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UITheme.BORDER), interior)
            : interior);
    }

    private void activar() {
        Resultado<String> resultado = controlador.activar(
            txtCodigo.getText(),
            txtCorreo.getText(),
            new String(txtContrasena.getPassword()),
            new String(txtRepetir.getPassword())
        );
        if (!resultado.exitoso()) {
            mostrarError(resultado.mensaje());
            txtContrasena.setText("");
            txtRepetir.setText("");
            return;
        }
        codigoActivado = resultado.dato();
        JOptionPane.showMessageDialog(this,
            "Cuenta activada correctamente.\n"
            + "Ya puede iniciar sesión con su código y la contraseña que eligió.",
            "Activar cuenta", JOptionPane.INFORMATION_MESSAGE);
        dispose();
    }

    private void mostrarError(String mensaje) {
        lblMensaje.setText("<html><div style='width:" + ANCHO_CAMPO + "px'>"
            + mensaje.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>")
            + "</div></html>");
        pack();
    }
}
