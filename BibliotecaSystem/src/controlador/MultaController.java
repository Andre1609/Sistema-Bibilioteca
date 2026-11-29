package controlador;

import dao.MultaDAO;
import dao.MultaDAO.Cobertura;
import dao.PrestamoDAO;
import modelo.MultaDetalle;
import modelo.Prestamo;
import modelo.PrestamoVencido;
import servicios.AuditoriaService;
import servicios.PrestamoService;
import util.SesionActual;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MultaController {
    private static final Logger LOGGER = Logger.getLogger(MultaController.class.getName());
    private static final String SIN_PERMISO = "Solo un administrador puede generar o cobrar multas.";
    private static final String ERROR_BD =
        "No se pudo completar la operación.\nVerifique la conexión con la base de datos.";

    private final MultaDAO multaDAO = new MultaDAO();
    private final PrestamoDAO prestamoDAO = new PrestamoDAO();

    public boolean puedeGestionar() {
        return SesionActual.esAdministrador();
    }

    public Resultado<List<PrestamoVencido>> listarVencidos() {
        try {
            Map<Integer, Cobertura> coberturas = multaDAO.coberturaPorPrestamo();
            List<PrestamoVencido> lista = new ArrayList<>();
            for (Prestamo prestamo : prestamoDAO.listarPrestamosVencidos()) {
                lista.add(convertir(prestamo, coberturas.get(prestamo.getIdPrestamo())));
            }
            return Resultado.exito("Préstamos vencidos cargados.", lista);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar los préstamos vencidos.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    public Resultado<List<MultaDetalle>> listarMultas() {
        try {
            return Resultado.exito("Multas cargadas.", multaDAO.listarDetalle());
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar las multas.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    public Resultado<BigDecimal> generar(int idPrestamo) {
        if (!puedeGestionar()) {
            return Resultado.error(SIN_PERMISO);
        }
        try {
            BigDecimal monto = multaDAO.generarPendiente(idPrestamo, PrestamoService.TARIFA_MULTA_DIARIA);
            if (monto == null) {
                return Resultado.error("Este préstamo no tiene días de retraso sin cobrar.\n"
                    + "Actualice la lista.");
            }
            AuditoriaService.registrar("GENERAR MULTA",
                "Préstamo ID: " + idPrestamo + " - " + dinero(monto));
            return Resultado.exito("Multa generada correctamente.", monto);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo generar la multa.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    public Resultado<Void> pagar(int idMulta) {
        if (!puedeGestionar()) {
            return Resultado.error(SIN_PERMISO);
        }
        try {
            if (!multaDAO.pagarSiPendiente(idMulta)) {
                return Resultado.error("La multa ya fue pagada o no existe.\nActualice la lista.");
            }
            AuditoriaService.registrar("COBRAR MULTA", "Multa ID: " + idMulta);
            return Resultado.exito("Multa marcada como pagada.", null);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar el pago de la multa.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    private PrestamoVencido convertir(Prestamo prestamo, Cobertura cobertura) {
        LocalDate vencimiento = prestamo.getFechaVencimiento().toLocalDate();
        long vencido = Math.max(0, ChronoUnit.DAYS.between(vencimiento, LocalDate.now()));
        long cubiertos = cobertura == null ? 0 : cobertura.diasCubiertos();
        long porCobrar = Math.max(0, vencido - cubiertos);
        BigDecimal monto = PrestamoService.TARIFA_MULTA_DIARIA.multiply(BigDecimal.valueOf(porCobrar));
        return new PrestamoVencido(
            prestamo.getIdPrestamo(),
            prestamo.getNombreEstudiante(),
            prestamo.getCodigoEstudiante(),
            prestamo.getFechaPrestamo().toLocalDate(),
            vencimiento,
            vencido,
            cubiertos,
            porCobrar,
            monto,
            cobertura != null && cobertura.pendientes()
        );
    }

    private String dinero(BigDecimal monto) {
        return String.format(Locale.US, "S/ %.2f", monto);
    }
}
