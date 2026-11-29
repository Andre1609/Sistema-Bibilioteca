package controlador;

import dao.EstudianteDAO;
import modelo.Estudiante;
import servicios.CuentaEstudianteService;
import servicios.PrestamoService;
import util.SesionActual;
import servicios.AuditoriaService;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public class EstudianteController {
    private static final Logger LOGGER = Logger.getLogger(EstudianteController.class.getName());
    private static final Pattern CODIGO = Pattern.compile("^[A-Za-z0-9]{4,20}$");
    private static final Pattern NOMBRE = Pattern.compile("^\\p{L}[\\p{L} .'-]*$");
    private static final Pattern CORREO =
        Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern TELEFONO = Pattern.compile("^[0-9+() -]{6,20}$");
    private static final String ERROR_BD =
        "No se pudo completar la operación.\nVerifique la conexión con la base de datos.";

    public record DatosEstudiante(String codigo, String nombres, String apellidos,
                                  String carrera, String correo, String telefono) {
    }

    private final EstudianteDAO estudianteDAO = new EstudianteDAO();
    private final PrestamoService prestamoService = new PrestamoService();
    private final CuentaEstudianteService cuentaService = new CuentaEstudianteService();

    public List<Estudiante> listar() {
        return estudianteDAO.listarEstudiantes();
    }

    public List<Estudiante> buscar(String criterio) {
        String texto = criterio == null ? "" : criterio.trim();
        return texto.isEmpty() ? listar() : estudianteDAO.buscarEstudiantes(texto);
    }

    public Resultado<Estudiante> registrar(DatosEstudiante datos) {
        Estudiante estudiante = new Estudiante();
        String error = validar(datos, estudiante);
        if (error != null) {
            return Resultado.error(error);
        }
        try {
            if (estudianteDAO.existeCodigo(estudiante.getCodigo(), -1)) {
                return Resultado.error(codigoRepetido(estudiante.getCodigo()));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo verificar el código del estudiante.", e);
            return Resultado.error(ERROR_BD);
        }
        if (!estudianteDAO.registrarEstudiante(estudiante)) {
            return Resultado.error("No se pudo registrar al estudiante.");
        }
        AuditoriaService.registrar("REGISTRAR ESTUDIANTE: " + estudiante.getCodigo());
        return Resultado.exito("Estudiante registrado correctamente.",
            estudianteDAO.buscarPorCodigo(estudiante.getCodigo()));
    }

    public Resultado<Void> editar(int idEstudiante, DatosEstudiante datos) {
        if (idEstudiante <= 0) {
            return Resultado.error("Seleccione un estudiante de la tabla.");
        }
        Estudiante estudiante = new Estudiante();
        String error = validar(datos, estudiante);
        if (error != null) {
            return Resultado.error(error);
        }
        estudiante.setIdEstudiante(idEstudiante);
        try {
            if (estudianteDAO.existeCodigo(estudiante.getCodigo(), idEstudiante)) {
                return Resultado.error(codigoRepetido(estudiante.getCodigo()));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo verificar el código del estudiante.", e);
            return Resultado.error(ERROR_BD);
        }
        if (!estudianteDAO.actualizarEstudiante(estudiante)) {
            return Resultado.error("No se pudo actualizar al estudiante.");
        }
        AuditoriaService.registrar("ACTUALIZAR ESTUDIANTE ID: " + idEstudiante);
        return Resultado.exito("Estudiante actualizado correctamente.", null);
    }

    public String motivoBloqueoBaja(int idEstudiante) {
        return prestamoService.validarBajaEstudiante(idEstudiante);
    }

    public Resultado<Void> eliminar(int idEstudiante) {
        if (idEstudiante <= 0) {
            return Resultado.error("Seleccione un estudiante de la tabla.");
        }
        String bloqueo = motivoBloqueoBaja(idEstudiante);
        if (bloqueo != null) {
            return Resultado.error(bloqueo);
        }
        if (!estudianteDAO.eliminarEstudiante(idEstudiante)) {
            return Resultado.error("No se pudo eliminar al estudiante.");
        }
        cuentaService.desactivarAcceso(idEstudiante);
        AuditoriaService.registrar("ELIMINAR ESTUDIANTE ID: " + idEstudiante);
        return Resultado.exito("Estudiante eliminado correctamente.", null);
    }

    private String codigoRepetido(String codigo) {
        return "Ya existe un estudiante con el código " + codigo + ".\n"
            + "Puede pertenecer a un estudiante dado de baja.";
    }

    private String validar(DatosEstudiante datos, Estudiante estudiante) {
        String codigo = limpiar(datos.codigo()).toUpperCase(Locale.ROOT);
        String nombres = limpiar(datos.nombres());
        String apellidos = limpiar(datos.apellidos());
        String carrera = limpiar(datos.carrera());
        String correo = limpiar(datos.correo());
        String telefono = limpiar(datos.telefono());
        if (codigo.isEmpty()) {
            return "El código es obligatorio.";
        }
        if (!CODIGO.matcher(codigo).matches()) {
            return "El código debe tener entre 4 y 20 letras o números, sin espacios.";
        }
        if (nombres.isEmpty()) {
            return "Los nombres son obligatorios.";
        }
        if (nombres.length() > 100 || !NOMBRE.matcher(nombres).matches()) {
            return "Los nombres solo pueden contener letras y espacios (máximo 100 caracteres).";
        }
        if (apellidos.isEmpty()) {
            return "Los apellidos son obligatorios.";
        }
        if (apellidos.length() > 100 || !NOMBRE.matcher(apellidos).matches()) {
            return "Los apellidos solo pueden contener letras y espacios (máximo 100 caracteres).";
        }
        if (carrera.length() > 100) {
            return "La carrera no puede superar los 100 caracteres.";
        }
        if (!correo.isEmpty() && (correo.length() > 100 || !CORREO.matcher(correo).matches())) {
            return "El correo no tiene un formato válido.";
        }
        if (!telefono.isEmpty() && !TELEFONO.matcher(telefono).matches()) {
            return "El teléfono solo puede contener dígitos, espacios y + ( ) - (de 6 a 20 caracteres).";
        }
        estudiante.setCodigo(codigo);
        estudiante.setNombres(nombres);
        estudiante.setApellidos(apellidos);
        estudiante.setCarrera(carrera.isEmpty() ? null : carrera);
        estudiante.setCorreo(correo.isEmpty() ? null : correo);
        estudiante.setTelefono(telefono.isEmpty() ? null : telefono);
        return null;
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
