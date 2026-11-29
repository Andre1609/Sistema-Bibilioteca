package modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MultaDetalle(int idMulta, String estudiante, String codigo,
                           LocalDate fechaVencimiento, int dias, BigDecimal monto,
                           LocalDate fechaGeneracion, LocalDate fechaPago, boolean pagada) {
}
