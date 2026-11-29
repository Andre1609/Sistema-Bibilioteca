package controlador;

import servicios.AuditoriaService;
import servicios.CuentaEstudianteService;
import servicios.CuentaEstudianteService.ResultadoActivacion;
import util.PoliticaContrasena;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class ActivacionController {
    private static final int MAX_INTENTOS = 5;
    private static final long BLOQUEO_MS = 60_000L;
    private static final long VENTANA_MS = 600_000L;
    private static final int MAX_REGISTROS = 500;
    private static final Pattern CODIGO = Pattern.compile("^[A-Za-z0-9]{4,20}$");
    private static final Pattern CORREO =
        Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final String MENSAJE_GENERICO =
        "No se pudo activar la cuenta con los datos ingresados.\n"
        + "Verifique su código y su correo institucional.\n"
        + "Si ya activó su cuenta, inicie sesión. Si olvidó su contraseña, "
        + "solicite su restablecimiento en la biblioteca.";
    private static final Map<String, Intento> INTENTOS = new ConcurrentHashMap<>();

    private record Intento(int fallos, long bloqueadoHasta, long ultimo) {
    }

    private final CuentaEstudianteService servicio = new CuentaEstudianteService();

    public Resultado<String> activar(String codigo, String correo, String contrasena, String repeticion) {
        String codigoLimpio = codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
        String correoLimpio = correo == null ? "" : correo.trim();
        String clave = contrasena == null ? "" : contrasena;
        String repetida = repeticion == null ? "" : repeticion;

        if (codigoLimpio.isEmpty() || correoLimpio.isEmpty() || clave.isEmpty() || repetida.isEmpty()) {
            return Resultado.error("Complete todos los campos.");
        }
        if (!CODIGO.matcher(codigoLimpio).matches()) {
            return Resultado.error("El código debe tener entre 4 y 20 letras o números, sin espacios.");
        }
        if (!CORREO.matcher(correoLimpio).matches()) {
            return Resultado.error("Ingrese un correo válido.");
        }
        if (!clave.equals(repetida)) {
            return Resultado.error("Las contraseñas no coinciden.");
        }
        String errorPolitica = PoliticaContrasena.validar(clave);
        if (errorPolitica != null) {
            return Resultado.error(errorPolitica);
        }

        long ahora = System.currentTimeMillis();
        Intento previo = INTENTOS.get(codigoLimpio);
        if (previo != null && previo.bloqueadoHasta() > ahora) {
            long segundos = (previo.bloqueadoHasta() - ahora + 999) / 1000;
            return Resultado.error("Demasiados intentos fallidos.\nIntente nuevamente en "
                + segundos + " segundo(s).");
        }

        ResultadoActivacion resultado = servicio.activar(codigoLimpio, correoLimpio, clave);
        switch (resultado) {
            case ACTIVADA -> {
                INTENTOS.remove(codigoLimpio);
                AuditoriaService.registrarAnonimo(codigoLimpio, "ACTIVACIÓN DE CUENTA",
                    "Cuenta activada por el propio estudiante");
                return Resultado.exito("Cuenta activada correctamente.", codigoLimpio);
            }
            case ERROR -> {
                return Resultado.error("No se pudo completar la activación.\nIntente nuevamente.");
            }
            default -> {
                registrarFallo(codigoLimpio);
                AuditoriaService.registrarAnonimo(codigoLimpio, "ACTIVACIÓN FALLIDA",
                    resultado == ResultadoActivacion.CUENTA_EXISTENTE
                        ? "El estudiante ya tiene una cuenta"
                        : "El código o el correo no coinciden");
                Intento actual = INTENTOS.get(codigoLimpio);
                if (actual != null && actual.bloqueadoHasta() > System.currentTimeMillis()) {
                    AuditoriaService.registrarAnonimo(codigoLimpio, "ACTIVACIÓN BLOQUEADA TEMPORALMENTE",
                        "Demasiados intentos fallidos");
                }
                return Resultado.error(MENSAJE_GENERICO);
            }
        }
    }

    private void registrarFallo(String codigo) {
        long ahora = System.currentTimeMillis();
        if (INTENTOS.size() > MAX_REGISTROS) {
            INTENTOS.entrySet().removeIf(e -> ahora - e.getValue().ultimo() > VENTANA_MS
                && e.getValue().bloqueadoHasta() < ahora);
        }
        INTENTOS.compute(codigo, (clave, previo) -> {
            boolean vigente = previo != null && ahora - previo.ultimo() <= VENTANA_MS;
            int fallos = vigente ? previo.fallos() + 1 : 1;
            return fallos >= MAX_INTENTOS
                ? new Intento(0, ahora + BLOQUEO_MS, ahora)
                : new Intento(fallos, 0, ahora);
        });
    }
}
