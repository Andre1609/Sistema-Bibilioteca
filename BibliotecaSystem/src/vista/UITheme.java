package vista;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ContainerAdapter;
import java.awt.event.ContainerEvent;

final class UITheme {
    static final Color NAVY = new Color(17, 29, 49);
    static final Color NAV_ACTIVE = new Color(34, 51, 77);
    static final Color NAV_HOVER = new Color(29, 45, 70);
    static final Color NAV_LABEL = new Color(178, 193, 214);
    static final Color NAV_SECONDARY = new Color(199, 210, 225);
    static final Color NAV_AXIS = new Color(86, 105, 132);
    static final Color NAV_MARKER = new Color(239, 243, 248);
    static final Color NAV_DIVIDER = new Color(48, 65, 89);
    static final Color INK = new Color(22, 36, 58);
    static final Color CANVAS = new Color(244, 242, 237);
    static final Color SURFACE = Color.WHITE;
    static final Color MUTED = new Color(86, 101, 121);
    static final Color BORDER = new Color(226, 229, 233);
    static final Color FIELD_BORDER = new Color(190, 197, 207);
    static final Color HEADER = new Color(238, 235, 228);
    static final Color AMBER = new Color(224, 180, 79);
    static final Color AMBER_TEXT = new Color(117, 81, 0);
    static final Color OVERDUE = new Color(209, 86, 86);
    static final Color OVERDUE_TEXT = new Color(155, 48, 48);
    static final Color SUCCESS_TEXT = new Color(31, 111, 67);
    static final Color ERROR_SURFACE = new Color(253, 240, 237);
    static final Color ERROR_BORDER = new Color(231, 184, 175);
    static final Color ERROR_TEXT = new Color(151, 48, 39);
    static final Color SELECTION = new Color(247, 239, 220);
    static final Color PALE = new Color(245, 242, 234);
    static final Font BODY = new Font("Segoe UI", Font.PLAIN, 14);
    static final Font SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    static final Font LABEL = new Font("Segoe UI", Font.BOLD, 11);
    static final Font HEADING = new Font("Segoe UI", Font.BOLD, 28);
    static final Font SUBHEADING = new Font("Segoe UI", Font.BOLD, 18);
    static final Font METRIC = new Font("Segoe UI", Font.BOLD, 30);

    private static final String MARCA = "uitheme.escuchando";

    private UITheme() {
    }

    static void aplicarTema(Component raiz) {
        aplicar(raiz);
    }

    private static void aplicar(Component componente) {
        if (componente instanceof JScrollBar) {
            return;
        }
        estilizar(componente);
        if (componente instanceof Container contenedor) {
            if (contenedor instanceof JComponent jc && jc.getClientProperty(MARCA) == null) {
                jc.putClientProperty(MARCA, Boolean.TRUE);
                contenedor.addContainerListener(new ContainerAdapter() {
                    @Override
                    public void componentAdded(ContainerEvent evento) {
                        aplicar(evento.getChild());
                    }
                });
            }
            for (Component hijo : contenedor.getComponents()) {
                aplicar(hijo);
            }
        }
    }

    private static void estilizar(Component c) {
        Font fuente = c.getFont();
        if (fuente != null && "Arial".equals(fuente.getName())) {
            c.setFont(new Font("Segoe UI", fuente.getStyle(), fuente.getSize()));
        }
        if (c instanceof JTableHeader) {
            return;
        }
        if (c instanceof JTable tabla) {
            estilizarTabla(tabla);
            return;
        }
        if (c instanceof JTextComponent campo) {
            estilizarCampo(campo);
            return;
        }
        if (c instanceof JComboBox<?> combo) {
            combo.setBackground(SURFACE);
            combo.setForeground(INK);
            return;
        }
        if (c instanceof JButton boton) {
            estilizarBoton(boton);
            return;
        }
        if (c instanceof JLabel etiqueta) {
            etiqueta.setForeground(mapearTexto(etiqueta.getForeground()));
            return;
        }
        if (c instanceof JScrollPane scroll) {
            scroll.setBackground(SURFACE);
            scroll.getViewport().setBackground(SURFACE);
            scroll.setBorder(mapearBorde(scroll.getBorder()));
            return;
        }
        if (c instanceof JTabbedPane pestanas) {
            pestanas.setBackground(CANVAS);
            pestanas.setForeground(INK);
            return;
        }
        if (c instanceof JPanel panel) {
            panel.setBackground(mapearFondo(panel.getBackground()));
            panel.setBorder(mapearBorde(panel.getBorder()));
        }
    }

    private static void estilizarTabla(JTable tabla) {
        tabla.setBackground(SURFACE);
        tabla.setForeground(INK);
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabla.setGridColor(BORDER);
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(true);
        tabla.setRowHeight(30);
        tabla.setSelectionBackground(SELECTION);
        tabla.setSelectionForeground(INK);
        tabla.setFillsViewportHeight(true);
        tabla.setDefaultRenderer(Object.class, new CeldaRenderer());
        JTableHeader cabecera = tabla.getTableHeader();
        if (cabecera != null) {
            cabecera.setBackground(HEADER);
            cabecera.setForeground(INK);
            cabecera.setFont(new Font("Segoe UI", Font.BOLD, 12));
            cabecera.setReorderingAllowed(false);
        }
    }

    private static void estilizarCampo(JTextComponent campo) {
        campo.setBackground(SURFACE);
        campo.setForeground(INK);
        campo.setCaretColor(INK);
        campo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        campo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FIELD_BORDER),
            BorderFactory.createEmptyBorder(0, 8, 0, 8)
        ));
        Dimension tamano = campo.getPreferredSize();
        campo.setPreferredSize(new Dimension(tamano.width, 30));
    }

    private static void estilizarBoton(JButton boton) {
        Container padre = boton.getParent();
        if (padre instanceof JScrollBar || padre instanceof JComboBox) {
            return;
        }
        Color fondo = mapearBoton(boton.getBackground());
        boton.setBackground(fondo);
        boton.setForeground(Color.WHITE);
        boton.setOpaque(true);
        boton.setContentAreaFilled(true);
        boton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        boton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(fondo.darker()),
            BorderFactory.createEmptyBorder(7, 16, 7, 16)
        ));
    }

    private static Color mapearBoton(Color color) {
        if (color == null) {
            return NAVY;
        }
        if (color.equals(new Color(0, 128, 0))) {
            return new Color(34, 112, 72);
        }
        if (color.equals(new Color(184, 134, 11))) {
            return new Color(150, 104, 14);
        }
        if (color.equals(new Color(178, 34, 34))) {
            return OVERDUE_TEXT;
        }
        if (color.equals(new Color(70, 130, 180))) {
            return NAVY;
        }
        if (color.equals(new Color(80, 80, 80))) {
            return MUTED;
        }
        return color;
    }

    private static Color mapearFondo(Color color) {
        if (color == null) {
            return null;
        }
        int luz = (color.getRed() * 299 + color.getGreen() * 587 + color.getBlue() * 114) / 1000;
        if (luz < 36) {
            return SURFACE;
        }
        if (luz < 48) {
            return CANVAS;
        }
        return color;
    }

    private static Color mapearTexto(Color color) {
        if (color == null) {
            return INK;
        }
        int r = color.getRed();
        int g = color.getGreen();
        int b = color.getBlue();
        if (r > 200 && g > 200 && b < 120) {
            return AMBER_TEXT;
        }
        if (r > 200 && g < 90 && b < 90) {
            return OVERDUE_TEXT;
        }
        if (g > 150 && r < 130 && b < 130) {
            return SUCCESS_TEXT;
        }
        int luz = (r * 299 + g * 587 + b * 114) / 1000;
        if (luz > 200) {
            return INK;
        }
        return color;
    }

    private static Border mapearBorde(Border borde) {
        if (borde instanceof TitledBorder titulado) {
            Color colorTitulo = titulado.getTitleColor();
            boolean rojo = colorTitulo != null && colorTitulo.getRed() > 150 && colorTitulo.getGreen() < 90;
            return BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(rojo ? OVERDUE : BORDER),
                titulado.getTitle(),
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 13),
                rojo ? OVERDUE_TEXT : INK
            );
        }
        return borde;
    }

    private static final class CeldaRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(
            JTable tabla, Object valor, boolean seleccionada, boolean enfoque, int fila, int columna
        ) {
            super.getTableCellRendererComponent(tabla, valor, seleccionada, false, fila, columna);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (!seleccionada) {
                setBackground(fila % 2 == 0 ? SURFACE : CANVAS);
                setForeground(INK);
            }
            return this;
        }
    }
}
