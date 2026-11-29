package vista;

import controlador.ReporteController;
import controlador.Resultado;
import reportes.FormatoExportacion;
import reportes.TablaReporte;
import reportes.TipoReporte;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class Reportes extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ReporteController reporteController = new ReporteController();
    private final DefaultTableModel modeloTabla = new DefaultTableModel() {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final List<JButton> botonesReporte = new ArrayList<>();
    private JLabel lblTitulo;
    private JLabel lblEstado;
    private JButton btnExportarCsv;
    private JButton btnExportarPdf;
    private TipoReporte tipoActual;
    private TablaReporte reporteActual;
    private SwingWorker<Resultado<TablaReporte>, Void> trabajo;

    public Reportes() {
        initComponents();
        cargar(TipoReporte.PRESTAMOS_ACTIVOS);
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(UITheme.CANVAS);

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 12));
        barra.setBackground(UITheme.SURFACE);
        barra.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER));
        for (TipoReporte tipo : TipoReporte.values()) {
            if (!reporteController.puedeVer(tipo)) {
                continue;
            }
            JButton boton = crearBoton(tipo.getTitulo(), UITheme.NAVY);
            boton.addActionListener(e -> cargar(tipo));
            botonesReporte.add(boton);
            barra.add(boton);
        }
        btnExportarCsv = crearBoton("Exportar CSV", new Color(34, 112, 72));
        btnExportarCsv.setEnabled(false);
        btnExportarCsv.addActionListener(e -> exportar(FormatoExportacion.CSV));
        btnExportarPdf = crearBoton("Exportar PDF", new Color(155, 48, 48));
        btnExportarPdf.setEnabled(false);
        btnExportarPdf.addActionListener(e -> exportar(FormatoExportacion.PDF));
        barra.add(btnExportarCsv);
        barra.add(btnExportarPdf);
        add(barra, BorderLayout.NORTH);

        lblTitulo = new JLabel("Seleccione un reporte", SwingConstants.LEFT);
        lblTitulo.setFont(UITheme.SUBHEADING);
        lblTitulo.setForeground(UITheme.INK);
        lblTitulo.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JTable tabla = new JTable(modeloTabla);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.getViewport().setBackground(UITheme.SURFACE);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, UITheme.BORDER));

        lblEstado = new JLabel(" ");
        lblEstado.setFont(UITheme.SMALL);
        lblEstado.setForeground(UITheme.MUTED);
        lblEstado.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));

        JPanel centro = new JPanel(new BorderLayout());
        centro.setBackground(UITheme.CANVAS);
        centro.add(lblTitulo, BorderLayout.NORTH);
        centro.add(scroll, BorderLayout.CENTER);
        centro.add(lblEstado, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
    }

    private void cargar(TipoReporte tipo) {
        if (trabajo != null && !trabajo.isDone()) {
            return;
        }
        tipoActual = tipo;
        habilitarBotones(false);
        lblEstado.setText("Generando reporte...");
        trabajo = new SwingWorker<Resultado<TablaReporte>, Void>() {
            @Override
            protected Resultado<TablaReporte> doInBackground() {
                return reporteController.generar(tipo);
            }

            @Override
            protected void done() {
                try {
                    mostrar(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    lblEstado.setText("No se pudo generar el reporte.");
                } finally {
                    habilitarBotones(true);
                }
            }
        };
        trabajo.execute();
    }

    private void mostrar(Resultado<TablaReporte> resultado) {
        if (!resultado.exitoso()) {
            lblEstado.setText(resultado.mensaje().replace("\n", " "));
            JOptionPane.showMessageDialog(this, resultado.mensaje(), "Reportes", JOptionPane.ERROR_MESSAGE);
            return;
        }
        reporteActual = resultado.dato();
        lblTitulo.setText(reporteActual.titulo());
        modeloTabla.setRowCount(0);
        modeloTabla.setColumnIdentifiers(reporteActual.columnas().toArray());
        for (Object[] fila : reporteActual.filas()) {
            modeloTabla.addRow(fila);
        }
        String nota = tipoActual == TipoReporte.AUDITORIA ? "  |  se muestran los 1000 más recientes" : "";
        lblEstado.setText(reporteActual.filas().size() + " registro(s)  |  generado el "
            + LocalDateTime.now().format(FECHA_HORA) + nota);
    }

    private void exportar(FormatoExportacion formato) {
        if (reporteActual == null) {
            return;
        }
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Exportar reporte (" + formato.name() + ")");
        selector.setFileFilter(new FileNameExtensionFilter(formato.getDescripcion(), formato.getExtension()));
        selector.setSelectedFile(new File(
            tipoActual.getArchivo() + "-" + LocalDate.now() + "." + formato.getExtension()));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destino = selector.getSelectedFile().toPath();
        if (!destino.getFileName().toString().toLowerCase().endsWith("." + formato.getExtension())) {
            destino = destino.resolveSibling(destino.getFileName() + "." + formato.getExtension());
        }
        if (Files.exists(destino)) {
            int respuesta = JOptionPane.showConfirmDialog(this,
                "El archivo ya existe. ¿Desea reemplazarlo?", "Exportar reporte",
                JOptionPane.YES_NO_OPTION);
            if (respuesta != JOptionPane.YES_OPTION) {
                return;
            }
        }
        Resultado<Path> resultado = reporteController.exportar(reporteActual, destino, formato);
        if (!resultado.exitoso()) {
            JOptionPane.showMessageDialog(this, resultado.mensaje(), "Exportar reporte",
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        int abrir = JOptionPane.showConfirmDialog(this,
            resultado.mensaje() + "\n" + resultado.dato() + "\n\n¿Desea abrir el archivo ahora?",
            "Exportar reporte", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
        if (abrir == JOptionPane.YES_OPTION) {
            abrirArchivo(resultado.dato());
        }
    }

    private void abrirArchivo(Path archivo) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(archivo.toFile());
                return;
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir el archivo.\nÁbralo desde su carpeta.",
                "Exportar reporte", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, "Este equipo no permite abrir archivos desde la aplicación.\n"
            + "Ábralo desde su carpeta.", "Exportar reporte", JOptionPane.INFORMATION_MESSAGE);
    }

    private void habilitarBotones(boolean habilitado) {
        for (JButton boton : botonesReporte) {
            boton.setEnabled(habilitado);
        }
        boolean puedeExportar = habilitado && reporteActual != null;
        btnExportarCsv.setEnabled(puedeExportar);
        btnExportarPdf.setEnabled(puedeExportar);
    }

    private JButton crearBoton(String texto, Color color) {
        JButton boton = new JButton(texto);
        boton.setBackground(color);
        boton.setForeground(Color.WHITE);
        boton.setOpaque(true);
        boton.setContentAreaFilled(true);
        boton.setFocusPainted(false);
        boton.setFont(UITheme.SMALL.deriveFont(Font.BOLD));
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        return boton;
    }
}
