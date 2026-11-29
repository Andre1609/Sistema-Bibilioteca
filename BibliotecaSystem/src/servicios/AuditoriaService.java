package servicios;

import dao.AuditoriaDAO;
import modelo.Usuario;
import util.SesionActual;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AuditoriaService {
    private static final Logger LOGGER = Logger.getLogger(AuditoriaService.class.getName());
    private static final Pattern PARTES = Pattern.compile("^(.+?)(?=\\s+ID\\b|:|\\s+-\\s|$)");
    private static final AuditoriaDAO DAO = new AuditoriaDAO();

    private AuditoriaService() {
    }

    public static void registrar(String descripcion) {
        String texto = descripcion == null ? "" : descripcion.trim();
        Matcher partes = PARTES.matcher(texto);
        if (partes.find()) {
            String accion = partes.group(1).trim();
            String detalle = texto.substring(partes.end()).replaceFirst("^[\\s:-]+", "").trim();
            registrar(accion, detalle);
        } else {
            registrar(texto, null);
        }
    }

    public static void registrar(String accion, String detalle) {
        registrarComo(SesionActual.getUsuario(), accion, detalle);
    }

    public static void registrarComo(Usuario actor, String accion, String detalle) {
        if (actor == null) {
            guardar(null, "(sistema)", null, accion, detalle);
            return;
        }
        String rol = actor.getRol() == null ? null : actor.getRol().getNombre();
        guardar(actor.getIdUsuario(), actor.getUsuario(), rol, accion, detalle);
    }

    public static void registrarAnonimo(String usuarioIntentado, String accion, String detalle) {
        guardar(null, usuarioIntentado, null, accion, detalle);
    }

    private static void guardar(Integer idUsuario, String usuario, String rol, String accion, String detalle) {
        boolean sinDetalle = detalle == null || detalle.isBlank();
        SesionActual.getEstructuras().registrarOperacion(accion + (sinDetalle ? "" : ": " + detalle));
        try {
            DAO.insertar(idUsuario, usuario, rol, accion, detalle);
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "No se pudo registrar la auditoría de la acción " + accion, e);
        }
    }
}
