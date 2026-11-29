package vista;

import modelo.Usuario;
import util.SesionActual;
import controlador.Resultado;
import controlador.UsuarioController;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URL;

public class LoginForm extends JFrame {
    private static final long serialVersionUID = 1L;
    private final UsuarioController usuarioController = new UsuarioController();
    private JTextField txtUsuario;
    private JPasswordField txtContrasena;
    private JButton btnIngresar;
    private JLabel lblError;

    public LoginForm() {
        initComponents();
    }

    private void initComponents() {
        setTitle("Sistema Biblioteca - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(880, 540);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.add(crearPanelMarca(), BorderLayout.WEST);
        root.add(crearPanelFormulario(), BorderLayout.CENTER);
        setContentPane(root);
        getRootPane().setDefaultButton(btnIngresar);
    }

    private JPanel crearPanelMarca() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UITheme.NAVY);
        panel.setPreferredSize(new Dimension(360, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(40, 36, 30, 36));

        JPanel logoCaja = new JPanel(new BorderLayout());
        logoCaja.setBackground(UITheme.SURFACE);
        logoCaja.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        URL url = getClass().getResource("/plates/utp-logo.png");
        if (url != null) {
            ImageIcon icono = new ImageIcon(url);
            int ancho = 220;
            int alto = Math.max(1, icono.getIconHeight() * ancho / Math.max(1, icono.getIconWidth()));
            Image imagen = icono.getImage().getScaledInstance(ancho, alto, Image.SCALE_SMOOTH);
            logoCaja.add(new JLabel(new ImageIcon(imagen), SwingConstants.CENTER), BorderLayout.CENTER);
        }
        JPanel logoPosicion = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        logoPosicion.setOpaque(false);
        logoPosicion.add(logoCaja);
        panel.add(logoPosicion, BorderLayout.NORTH);

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(Box.createVerticalGlue());

        JPanel barra = new JPanel();
        barra.setBackground(UITheme.AMBER);
        barra.setPreferredSize(new Dimension(48, 4));
        barra.setMaximumSize(new Dimension(48, 4));
        barra.setAlignmentX(Component.LEFT_ALIGNMENT);
        textos.add(barra);
        textos.add(Box.createVerticalStrut(18));

        JLabel titulo = new JLabel("Sistema Biblioteca");
        titulo.setForeground(Color.WHITE);
        titulo.setFont(UITheme.HEADING);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        textos.add(titulo);
        textos.add(Box.createVerticalStrut(10));

        JLabel descripcion = new JLabel(
                "<html>Préstamos, devoluciones<br>y seguimiento de libros<br>universitarios.</html>");
        descripcion.setForeground(UITheme.NAV_SECONDARY);
        descripcion.setFont(UITheme.BODY);
        descripcion.setAlignmentX(Component.LEFT_ALIGNMENT);
        textos.add(descripcion);
        textos.add(Box.createVerticalGlue());
        panel.add(textos, BorderLayout.CENTER);

        JLabel pie = new JLabel("UTP | Gestión bibliotecaria");
        pie.setForeground(UITheme.NAV_LABEL);
        pie.setFont(UITheme.SMALL);
        panel.add(pie, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearPanelFormulario() {
        JPanel fondo = new JPanel(new GridBagLayout());
        fondo.setBackground(UITheme.CANVAS);

        JPanel tarjeta = new JPanel();
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBackground(UITheme.SURFACE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER),
            BorderFactory.createEmptyBorder(32, 32, 32, 32)
        ));
        tarjeta.setPreferredSize(new Dimension(380, 470));

        JLabel titulo = new JLabel("Iniciar sesión");
        titulo.setForeground(UITheme.INK);
        titulo.setFont(UITheme.HEADING.deriveFont(24f));
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(titulo);
        tarjeta.add(Box.createVerticalStrut(6));

        JLabel subtitulo = new JLabel("Ingresa con tu usuario y contraseña");
        subtitulo.setForeground(UITheme.MUTED);
        subtitulo.setFont(UITheme.SMALL);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(subtitulo);
        tarjeta.add(Box.createVerticalStrut(28));

        tarjeta.add(crearEtiqueta("USUARIO"));
        tarjeta.add(Box.createVerticalStrut(6));
        txtUsuario = new JTextField();
        estilizarCampo(txtUsuario);
        tarjeta.add(txtUsuario);
        tarjeta.add(Box.createVerticalStrut(18));

        tarjeta.add(crearEtiqueta("CONTRASEÑA"));
        tarjeta.add(Box.createVerticalStrut(6));
        txtContrasena = new JPasswordField();
        estilizarCampo(txtContrasena);
        tarjeta.add(txtContrasena);
        tarjeta.add(Box.createVerticalStrut(10));

        lblError = new JLabel(" ");
        lblError.setForeground(UITheme.ERROR_TEXT);
        lblError.setFont(UITheme.SMALL);
        lblError.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(lblError);
        tarjeta.add(Box.createVerticalStrut(14));

        btnIngresar = new BotonPrimario("Iniciar sesión");
        btnIngresar.addActionListener(e -> autenticar());
        tarjeta.add(btnIngresar);

        tarjeta.add(Box.createVerticalStrut(14));
        JButton btnActivar = crearEnlace("¿Primera vez? Activar cuenta");
        btnActivar.addActionListener(e -> abrirActivacion());
        tarjeta.add(btnActivar);

        tarjeta.add(Box.createVerticalGlue());

        fondo.add(tarjeta);
        return fondo;
    }

    private JLabel crearEtiqueta(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(UITheme.MUTED);
        etiqueta.setFont(UITheme.LABEL);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        return etiqueta;
    }
    private JButton crearEnlace(String texto) {
        JButton enlace = new JButton("<html><u>" + texto + "</u></html>");
        enlace.setFont(UITheme.SMALL.deriveFont(Font.BOLD));
        enlace.setForeground(UITheme.NAVY);
        enlace.setContentAreaFilled(false);
        enlace.setBorderPainted(false);
        enlace.setFocusPainted(false);
        enlace.setOpaque(false);
        enlace.setHorizontalAlignment(SwingConstants.CENTER);
        enlace.setAlignmentX(Component.LEFT_ALIGNMENT);
        enlace.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        enlace.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return enlace;
    }

    private void abrirActivacion() {
        DialogoActivacion dialogo = new DialogoActivacion(this);
        dialogo.setVisible(true);
        String codigo = dialogo.getCodigoActivado();
        if (codigo != null) {
            txtUsuario.setText(codigo);
            txtContrasena.setText("");
            lblError.setText(" ");
            txtContrasena.requestFocusInWindow();
        }
    }

    private void estilizarCampo(JTextComponent campo) {
        campo.setFont(UITheme.BODY);
        campo.setForeground(UITheme.INK);
        campo.setCaretColor(UITheme.INK);
        campo.setBackground(UITheme.SURFACE);
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setPreferredSize(new Dimension(300, 40));
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        campo.setBorder(crearBordeCampo(UITheme.BORDER));
        campo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent evento) {
                campo.setBorder(crearBordeCampo(UITheme.NAVY));
            }

            @Override
            public void focusLost(FocusEvent evento) {
                campo.setBorder(crearBordeCampo(UITheme.BORDER));
            }
        });
    }

    private Border crearBordeCampo(Color color) {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color, 1),
            BorderFactory.createEmptyBorder(0, 10, 0, 10)
        );
    }

    private void autenticar() {
        String usuario = txtUsuario.getText();
        String contrasena = new String(txtContrasena.getPassword());

        Resultado<Usuario> resultado = usuarioController.iniciarSesion(usuario, contrasena);
        if (!resultado.exitoso()) {
            lblError.setText("<html>" + resultado.mensaje().replace("\n", "<br>") + "</html>");
            txtContrasena.setText("");
            txtContrasena.requestFocusInWindow();
            return;
        }

        SesionActual.setUsuario(resultado.dato());
        PanelPrincipal panel = new PanelPrincipal();
        panel.setExtendedState(JFrame.MAXIMIZED_BOTH);
        panel.setVisible(true);
        dispose();
    }

    private static final class BotonPrimario extends JButton {
        private static final long serialVersionUID = 1L;
        private boolean hover;

        BotonPrimario(String texto) {
            super(texto);
            setFont(UITheme.BODY.deriveFont(Font.BOLD));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(300, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent evento) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent evento) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics graficos) {
            Graphics2D g = (Graphics2D) graficos.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(hover ? UITheme.NAV_ACTIVE : UITheme.NAVY);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g.setColor(UITheme.AMBER);
            g.fillRoundRect(0, getHeight() - 4, getWidth(), 4, 4, 4);
            if (hasFocus()) {
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 9, 9);
            }
            g.dispose();
            super.paintComponent(graficos);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginForm().setVisible(true));
    }
}