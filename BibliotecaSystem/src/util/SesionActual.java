package util;

import estructuras.EstructurasDatos;
import modelo.Usuario;

public class SesionActual {
    private static Usuario usuarioActual = null;
    private static final EstructurasDatos estructuras = new EstructurasDatos();

    public static void setUsuario(Usuario u) { usuarioActual = u; }
    public static Usuario getUsuario() { return usuarioActual; }
    public static void cerrarSesion() { usuarioActual = null; }

    public static String getRolActual() {
        if (usuarioActual != null) return usuarioActual.getRol().getNombre();
        return "";
    }

    public static boolean esAdministrador() {
        return getRolActual().toUpperCase().contains("ADMIN");
    }

    public static EstructurasDatos getEstructuras() {
        return estructuras;
    }
}
