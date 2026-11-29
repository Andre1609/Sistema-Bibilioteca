package controlador;

import dao.UsuarioDAO;
import modelo.Rol;
import modelo.Usuario;
import util.PoliticaContrasena;
import util.SesionActual;
import servicios.AuditoriaService;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public class UsuarioController {
    private static final Logger LOGGER = Logger.getLogger(UsuarioController.class.getName());
    private static final int MAX_INTENTOS = 5;
    private static final long BLOQUEO_MS = 60_000L;
    private static final long VENTANA_MS = 600_000L;
    private static final Pattern NOMBRE_USUARIO = Pattern.compile("^\\p{L}[\\p{L}0-9 ._-]{2,49}$");
    private static final String SIN_PERMISO = "Solo un administrador puede gestionar usuarios.";
    private static final String ERROR_BD =
        "No se pudo completar la operación.\nVerifique la conexión con la base de datos.";
    private static final Map<String, Intento> INTENTOS = new ConcurrentHashMap<>();

    private record Intento(int fallos, long bloqueadoHasta, long ultimo) {
    }

    public record DatosUsuario(String usuario, String contrasena, Rol rol) {
    }

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    public Resultado<Usuario> iniciarSesion(String usuario, String contrasena) {
        String nombre = usuario == null ? "" : usuario.trim();
        if (nombre.isEmpty() || contrasena == null || contrasena.isEmpty()) {
            return Resultado.error("Complete todos los campos.");
        }
        String clave = nombre.toLowerCase(Locale.ROOT);
        long ahora = System.currentTimeMillis();
        Intento previo = INTENTOS.get(clave);
        if (previo != null && previo.bloqueadoHasta() > ahora) {
            long segundos = (previo.bloqueadoHasta() - ahora + 999) / 1000;
            return Resultado.error("Demasiados intentos fallidos.\nIntente nuevamente en "
                + segundos + " segundo(s).");
        }
        try {
            Usuario autenticado = usuarioDAO.autenticar(nombre, contrasena);
            if (autenticado == null) {
                registrarFallo(clave);
                AuditoriaService.registrarAnonimo(nombre, "INICIO DE SESIÓN FALLIDO", "Credenciales incorrectas");
                Intento actual = INTENTOS.get(clave);
                if (actual != null && actual.bloqueadoHasta() > System.currentTimeMillis()) {
                    AuditoriaService.registrarAnonimo(nombre, "CUENTA BLOQUEADA TEMPORALMENTE",
                        "Demasiados intentos fallidos");
                }
                return Resultado.error("Usuario o contraseña incorrectos.");
            }
            INTENTOS.remove(clave);
            AuditoriaService.registrarComo(autenticado, "INICIO DE SESIÓN", autenticado.getUsuario());
            return Resultado.exito("Sesión iniciada.", autenticado);
        } catch (SQLException | IllegalStateException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron verificar las credenciales.", e);
            return Resultado.error("No se pudieron verificar las credenciales.\n"
                + "Contacte al administrador del sistema.");
        }
    }

    public List<Usuario> listar() {
        return SesionActual.esAdministrador() ? usuarioDAO.listarUsuarios() : List.of();
    }

    public List<Rol> listarRoles() {
        return usuarioDAO.listarRoles();
    }

    public Resultado<Void> registrar(DatosUsuario datos) {
        if (!SesionActual.esAdministrador()) {
            return Resultado.error(SIN_PERMISO);
        }
        String error = validar(datos, true);
        if (error != null) {
            return Resultado.error(error);
        }
        String nombre = datos.usuario().trim();
        try {
            if (usuarioDAO.existeUsuario(nombre, -1)) {
                return Resultado.error("Ya existe un usuario con ese nombre.");
            }
            Usuario nuevo = new Usuario(0, nombre, datos.contrasena(), datos.rol(), true, 0);
            if (!usuarioDAO.registrarUsuario(nuevo)) {
                return Resultado.error("No se pudo registrar el usuario.");
            }
            AuditoriaService.registrar("REGISTRAR USUARIO: " + nombre);
            return Resultado.exito("Usuario registrado correctamente.", null);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar el usuario.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    public Resultado<Void> editar(int idUsuario, DatosUsuario datos) {
        if (!SesionActual.esAdministrador()) {
            return Resultado.error(SIN_PERMISO);
        }
        if (idUsuario <= 0) {
            return Resultado.error("Seleccione un usuario de la tabla.");
        }
        String error = validar(datos, false);
        if (error != null) {
            return Resultado.error(error);
        }
        String nombre = datos.usuario().trim();
        try {
            if (usuarioDAO.existeUsuario(nombre, idUsuario)) {
                return Resultado.error("Ya existe otro usuario con ese nombre.");
            }
            String rolActual = usuarioDAO.obtenerRolDeUsuario(idUsuario);
            if (rolActual == null) {
                return Resultado.error("El usuario ya no existe.\nActualice la lista.");
            }
            boolean eraAdmin = esAdministrador(rolActual);
            boolean seraAdmin = esAdministrador(datos.rol().getNombre());
            if (idUsuario == SesionActual.getUsuario().getIdUsuario() && eraAdmin != seraAdmin) {
                return Resultado.error("No puede cambiar su propio rol.");
            }
            if (eraAdmin && !seraAdmin && usuarioDAO.contarAdministradoresActivos() <= 1) {
                return Resultado.error("Debe existir al menos un administrador activo.");
            }
            Usuario actualizado = new Usuario(idUsuario, nombre, datos.contrasena(), datos.rol(), true, 0);
            if (!usuarioDAO.actualizarUsuario(actualizado)) {
                return Resultado.error("No se pudo actualizar el usuario.");
            }
            AuditoriaService.registrar("ACTUALIZAR USUARIO ID: " + idUsuario);
            return Resultado.exito("Usuario actualizado correctamente.", null);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo actualizar el usuario.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    public Resultado<Void> eliminar(int idUsuario) {
        if (!SesionActual.esAdministrador()) {
            return Resultado.error(SIN_PERMISO);
        }
        if (idUsuario <= 0) {
            return Resultado.error("Seleccione un usuario de la tabla.");
        }
        if (idUsuario == SesionActual.getUsuario().getIdUsuario()) {
            return Resultado.error("No puede eliminar la cuenta con la que inició sesión.");
        }
        try {
            String rol = usuarioDAO.obtenerRolDeUsuario(idUsuario);
            if (rol == null) {
                return Resultado.error("El usuario ya no existe.\nActualice la lista.");
            }
            if (esAdministrador(rol) && usuarioDAO.contarAdministradoresActivos() <= 1) {
                return Resultado.error("Debe existir al menos un administrador activo.");
            }
            if (!usuarioDAO.eliminarUsuario(idUsuario)) {
                return Resultado.error("No se pudo eliminar el usuario.\n"
                    + "Si registró préstamos, no puede borrarse.");
            }
            AuditoriaService.registrar("ELIMINAR USUARIO ID: " + idUsuario);
            return Resultado.exito("Usuario eliminado correctamente.", null);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo eliminar el usuario.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    public Resultado<String> consultarContrasena(Usuario usuario) {
        if (!SesionActual.esAdministrador()) {
            return Resultado.error(SIN_PERMISO);
        }
        String contrasena = usuarioDAO.obtenerContrasena(usuario.getIdUsuario());
        if (contrasena == null) {
            return Resultado.error("No se pudo recuperar la contraseña.");
        }
        AuditoriaService.registrar(
            "CONSULTÓ CONTRASEÑA DE: " + usuario.getUsuario());
        return Resultado.exito("Contraseña recuperada.", contrasena);
    }

    public String estudianteVinculado(int idUsuario) {
        return usuarioDAO.obtenerEstudianteVinculado(idUsuario);
    }

    private void registrarFallo(String clave) {
        long ahora = System.currentTimeMillis();
        INTENTOS.compute(clave, (k, previo) -> {
            boolean vigente = previo != null && ahora - previo.ultimo() <= VENTANA_MS;
            int fallos = vigente ? previo.fallos() + 1 : 1;
            return fallos >= MAX_INTENTOS
                ? new Intento(0, ahora + BLOQUEO_MS, ahora)
                : new Intento(fallos, 0, ahora);
        });
    }

    private boolean esAdministrador(String nombreRol) {
        return nombreRol != null && nombreRol.toUpperCase(Locale.ROOT).contains("ADMIN");
    }

    private String validar(DatosUsuario datos, boolean contrasenaObligatoria) {
        String nombre = datos.usuario() == null ? "" : datos.usuario().trim();
        if (nombre.isEmpty()) {
            return "El usuario es obligatorio.";
        }
        if (!NOMBRE_USUARIO.matcher(nombre).matches()) {
            return "El usuario debe tener entre 3 y 50 caracteres, empezar con una letra\n"
                + "y usar solo letras, números, espacios, punto, guion o guion bajo.";
        }
        if (datos.rol() == null) {
            return "Seleccione un rol.";
        }
        String contrasena = datos.contrasena() == null ? "" : datos.contrasena();
        if (contrasena.isEmpty()) {
            return contrasenaObligatoria ? "La contraseña es obligatoria." : null;
        }
        String error = PoliticaContrasena.validar(contrasena);
        return error == null ? null : error + "\n\n" + PoliticaContrasena.REQUISITOS;
    }
}
