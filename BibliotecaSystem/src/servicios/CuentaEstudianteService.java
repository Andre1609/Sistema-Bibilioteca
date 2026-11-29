package servicios;

import dao.EstudianteDAO;
import dao.UsuarioDAO;
import modelo.Estudiante;
import modelo.Usuario;
import util.GeneradorContrasena;
import util.PoliticaContrasena;

public class CuentaEstudianteService {

    public enum ResultadoActivacion {
        ACTIVADA, DATOS_NO_COINCIDEN, CUENTA_EXISTENTE, ERROR
    }

    public record Credencial(String usuario, String contrasena) {
    }

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final EstudianteDAO estudianteDAO = new EstudianteDAO();

    public Usuario obtenerCuenta(int idEstudiante) {
        return usuarioDAO.buscarPorEstudiante(idEstudiante);
    }

    public String validarContrasena(String contrasena) {
        return PoliticaContrasena.validar(contrasena);
    }

    public Credencial asignarAcceso(Estudiante estudiante, String contrasena) {
        Usuario existente = usuarioDAO.buscarPorEstudiante(estudiante.getIdEstudiante());
        Credencial credencial;
        if (existente != null) {
            credencial = usuarioDAO.restablecerContrasena(existente.getIdUsuario(), contrasena)
                ? new Credencial(existente.getUsuario(), contrasena)
                : null;
        } else {
            credencial = usuarioDAO.crearCuentaEstudiante(
                    estudiante.getIdEstudiante(), estudiante.getCodigo(), contrasena)
                ? new Credencial(estudiante.getCodigo(), contrasena)
                : null;
        }
        if (credencial != null) {
            AuditoriaService.registrar(
                existente != null ? "CAMBIÓ CONTRASEÑA DE ESTUDIANTE" : "CREÓ ACCESO DE ESTUDIANTE",
                estudiante.getCodigo());
        }
        return credencial;
    }

    public Credencial generarAcceso(Estudiante estudiante) {
        return asignarAcceso(estudiante, GeneradorContrasena.generar());
    }

    public String consultarContrasena(Usuario cuenta) {
        String contrasena = usuarioDAO.obtenerContrasena(cuenta.getIdUsuario());
        if (contrasena != null) {
            AuditoriaService.registrar("CONSULTÓ CONTRASEÑA DE", cuenta.getUsuario());
        }
        return contrasena;
    }

    public void desactivarAcceso(int idEstudiante) {
        usuarioDAO.cambiarEstadoCuentaEstudiante(idEstudiante, false);
    }

    public ResultadoActivacion activar(String codigo, String correo, String contrasena) {
        Estudiante estudiante = estudianteDAO.buscarPorCodigo(codigo);
        if (estudiante == null || !correoCoincide(estudiante.getCorreo(), correo)) {
            return ResultadoActivacion.DATOS_NO_COINCIDEN;
        }
        if (usuarioDAO.buscarPorEstudiante(estudiante.getIdEstudiante()) != null) {
            return ResultadoActivacion.CUENTA_EXISTENTE;
        }
        return usuarioDAO.crearCuentaEstudiante(
                estudiante.getIdEstudiante(), estudiante.getCodigo(), contrasena)
            ? ResultadoActivacion.ACTIVADA
            : ResultadoActivacion.ERROR;
    }

    private boolean correoCoincide(String registrado, String ingresado) {
        if (registrado == null || registrado.isBlank() || ingresado == null) {
            return false;
        }
        return registrado.trim().equalsIgnoreCase(ingresado.trim());
    }
}
