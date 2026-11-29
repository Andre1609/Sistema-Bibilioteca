package modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PrestamoVencido(int idPrestamo, String estudiante, String codigo,
                              LocalDate fechaPrestamo, LocalDate fechaVencimiento,
                              long diasVencido, long diasCubiertos, long diasPorCobrar,
                              BigDecimal montoPorCobrar, boolean tienePendientes) {
}