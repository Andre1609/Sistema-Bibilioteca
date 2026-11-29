package modelo;

import java.util.List;

public record ResumenBiblioteca(
    int ejemplaresDisponibles,
    int prestamosActivos,
    int prestamosVencidos,
    int multasPendientes,
    List<Prestamo> proximosVencimientos
) {
    public ResumenBiblioteca {
        proximosVencimientos = List.copyOf(proximosVencimientos);
    }
}
