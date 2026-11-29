package vista;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;
import java.awt.Font;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

final class EstadoPrestamo {
    private static final int DIAS_ALERTA = 2;

    private EstadoPrestamo() {
    }

    static String describir(String estado, LocalDate vencimiento) {
        if (estado != null && !estado.equalsIgnoreCase("ACTIVO")) {
            return estado.toUpperCase();
        }
        if (vencimiento == null) {
            return "ACTIVO";
        }
        long dias = ChronoUnit.DAYS.between(LocalDate.now(), vencimiento);
        if (dias < 0) {
            return "VENCIDO · " + (-dias) + " d de retraso";
        }
        if (dias == 0) {
            return "VENCE HOY";
        }
        if (dias <= DIAS_ALERTA) {
            return "POR VENCER · " + dias + " d";
        }
        return "ACTIVO · " + dias + " d restantes";
    }

    static final class Renderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(
            JTable tabla, Object valor, boolean seleccionada, boolean enfoque, int fila, int columna
        ) {
            super.getTableCellRendererComponent(tabla, valor, seleccionada, false, fila, columna);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            setFont(getFont().deriveFont(Font.BOLD));
            if (!seleccionada) {
                setBackground(fila % 2 == 0 ? UITheme.SURFACE : UITheme.CANVAS);
            }
            String texto = valor == null ? "" : valor.toString();
            if (texto.startsWith("VENCIDO")) {
                setForeground(UITheme.OVERDUE_TEXT);
            } else if (texto.startsWith("VENCE") || texto.startsWith("POR VENCER")) {
                setForeground(UITheme.AMBER_TEXT);
            } else if (texto.startsWith("ACTIVO")) {
                setForeground(UITheme.SUCCESS_TEXT);
            } else {
                setForeground(UITheme.MUTED);
            }
            return this;
        }
    }
}