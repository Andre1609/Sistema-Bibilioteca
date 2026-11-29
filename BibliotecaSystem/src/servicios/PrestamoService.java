package servicios;

import dao.MultaDAO;
import dao.PrestamoDAO;
import java.math.BigDecimal;
import java.sql.SQLException;

public class PrestamoService {
    public static final int MAX_PRESTAMOS_ACTIVOS = 2;
    public static final BigDecimal TARIFA_MULTA_DIARIA = new BigDecimal("1.00");
    private final PrestamoDAO prestamoDAO = new PrestamoDAO();
    private final MultaDAO multaDAO = new MultaDAO();

    public String validarSolicitud(int idEstudiante) {
        try {
            int multas = multaDAO.contarMultasPendientes(idEstudiante);
            if (multas > 0) {
                return "Tiene " + multas + " multa(s) pendiente(s) de pago.\n"
                     + "Debe cancelarla(s) antes de realizar un nuevo préstamo.";
            }
            int vencidos = prestamoDAO.contarPrestamosVencidos(idEstudiante);
            if (vencidos > 0) {
                return "Tiene " + vencidos + " préstamo(s) vencido(s) sin devolver.\n"
                     + "Debe devolver el libro antes de pedir otro.";
            }
            int activos = prestamoDAO.contarPrestamosActivos(idEstudiante);
            if (activos >= MAX_PRESTAMOS_ACTIVOS) {
                return "Ya tiene " + activos + " préstamo(s) activo(s).\n"
                     + "El máximo permitido es " + MAX_PRESTAMOS_ACTIVOS + ".";
            }
            return null;
        } catch (SQLException e) {
            return "No se pudo verificar el estado del estudiante.\nIntente nuevamente.";
        }
    }
    public String validarBajaEstudiante(int idEstudiante) {
        try {
            int multas = multaDAO.contarMultasPendientes(idEstudiante);
            if (multas > 0) {
                return "El estudiante tiene " + multas + " multa(s) pendiente(s) de pago.\n"
                     + "Debe cancelarla(s) antes de eliminarlo.";
            }
            int activos = prestamoDAO.contarPrestamosActivos(idEstudiante);
            if (activos > 0) {
                return "El estudiante tiene " + activos + " préstamo(s) sin devolver.\n"
                     + "Registre las devoluciones antes de eliminarlo.";
            }
            return null;
        } catch (SQLException e) {
            return "No se pudo verificar el estado del estudiante.\nIntente nuevamente.";
        }
    }
}
