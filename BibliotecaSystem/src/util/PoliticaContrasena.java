package util;

import java.util.ArrayList;
import java.util.List;

public final class PoliticaContrasena {
    public static final int LONGITUD_MINIMA = 8;
    public static final int LONGITUD_MAXIMA = 64;
    public static final String REQUISITOS =
        "Mínimo " + LONGITUD_MINIMA + " caracteres, con una mayúscula, una minúscula, "
        + "un número y un carácter especial (por ejemplo ! @ # $ % & *). Sin espacios.";

    private PoliticaContrasena() {
    }

    public static String validar(String contrasena) {
        if (contrasena == null
            || contrasena.length() < LONGITUD_MINIMA
            || contrasena.length() > LONGITUD_MAXIMA) {
            return "La contraseña debe tener entre " + LONGITUD_MINIMA
                + " y " + LONGITUD_MAXIMA + " caracteres.";
        }
        boolean mayuscula = false;
        boolean minuscula = false;
        boolean numero = false;
        boolean especial = false;
        for (char c : contrasena.toCharArray()) {
            if (Character.isWhitespace(c)) {
                return "La contraseña no puede contener espacios.";
            }
            if (Character.isUpperCase(c)) {
                mayuscula = true;
            } else if (Character.isLowerCase(c)) {
                minuscula = true;
            } else if (Character.isDigit(c)) {
                numero = true;
            } else {
                especial = true;
            }
        }
        List<String> faltantes = new ArrayList<>();
        if (!mayuscula) {
            faltantes.add("una mayúscula");
        }
        if (!minuscula) {
            faltantes.add("una minúscula");
        }
        if (!numero) {
            faltantes.add("un número");
        }
        if (!especial) {
            faltantes.add("un carácter especial");
        }
        return faltantes.isEmpty()
            ? null
            : "La contraseña debe incluir " + String.join(", ", faltantes) + ".";
    }
}
