package controlador;

import dao.MultaDAO;
import dao.PrestamoDAO;
import modelo.Prestamo;
import servicios.PrestamoService;
import util.SesionActual;
import servicios.AuditoriaService;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PrestamoController {
    public static final int DIAS_DE_PRESTAMO = 7;
    private static final Logger LOGGER = Logger.getLogger(PrestamoController.class.getName());

    private final PrestamoDAO prestamoDAO = new PrestamoDAO();
    private final MultaDAO multaDAO = new MultaDAO();
    private final PrestamoService prestamoService = new PrestamoService();

    public Resultado<LocalDate> solicitar(int idUsuario, int idEstudiante, int idLibro) {
        if (idEstudiante <= 0) {
            return Resultado.error("El usuario no está vinculado a un estudiante.\nContacte al administrador.");
        }
        String bloqueo = prestamoService.validarSolicitud(idEstudiante);
        if (bloqueo != null) {
            return Resultado.error(bloqueo);
        }

        LocalDate hoy = LocalDate.now();
        LocalDate vencimiento = hoy.plusDays(DIAS_DE_PRESTAMO);
        Prestamo prestamo = new Prestamo();
        prestamo.setFechaPrestamo(Date.valueOf(hoy));
        prestamo.setFechaVencimiento(Date.valueOf(vencimiento));
        prestamo.setIdUsuario(idUsuario);
        prestamo.setIdEstudiante(idEstudiante);

        SesionActual.getEstructuras().encolarPrestamo(prestamo);
        Prestamo enProceso = SesionActual.getEstructuras().procesarPrestamo();

        try {
            int idPrestamo = prestamoDAO.registrarPrestamoCompleto(enProceso, idLibro);
            if (idPrestamo < 0) {
                return Resultado.error("El libro no tiene ejemplares disponibles.");
            }
            AuditoriaService.registrar(
                "REGISTRAR PRÉSTAMO ID: " + idPrestamo + " - Estudiante ID: " + idEstudiante);
            return Resultado.exito("Préstamo registrado correctamente.", vencimiento);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar el préstamo.", e);
            return Resultado.error("No se pudo registrar el préstamo.\nIntente nuevamente.");
        }
    }

    public Resultado<Void> devolver(int idPrestamo) {
        try {
            if (!prestamoDAO.registrarDevolucionCompleta(idPrestamo, PrestamoService.TARIFA_MULTA_DIARIA)) {
                return Resultado.error("El préstamo ya fue devuelto o no existe.");
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar la devolución.", e);
            return Resultado.error("No se pudo registrar la devolución.\nIntente nuevamente.");
        }
        AuditoriaService.registrar("REGISTRAR DEVOLUCIÓN ID: " + idPrestamo);

        String mensaje = "Devolución registrada correctamente.";
        try {
            BigDecimal multa = multaDAO.montoPendientePorPrestamo(idPrestamo);
            if (multa != null) {
                mensaje += "\nDevolución tardía: multa de S/ "
                    + String.format(Locale.US, "%.2f", multa) + " pendiente de pago.";
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "No se pudo consultar la multa del préstamo " + idPrestamo, e);
        }
        return Resultado.exito(mensaje, null);
    }
}
