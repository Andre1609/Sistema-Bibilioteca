package util;

import java.security.SecureRandom;

public final class GeneradorContrasena {
    private static final String MAYUSCULAS = "ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final String MINUSCULAS = "abcdefghijkmnpqrstuvwxyz";
    private static final String NUMEROS = "23456789";
    private static final String ESPECIALES = "!@#$%&*?";
    private static final String TODOS = MAYUSCULAS + MINUSCULAS + NUMEROS + ESPECIALES;
    private static final int LONGITUD = 10;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private GeneradorContrasena() {
    }

    public static String generar() {
        char[] caracteres = new char[LONGITUD];
        caracteres[0] = elegir(MAYUSCULAS);
        caracteres[1] = elegir(MINUSCULAS);
        caracteres[2] = elegir(NUMEROS);
        caracteres[3] = elegir(ESPECIALES);
        for (int i = 4; i < LONGITUD; i++) {
            caracteres[i] = elegir(TODOS);
        }
        for (int i = LONGITUD - 1; i > 0; i--) {
            int j = ALEATORIO.nextInt(i + 1);
            char temporal = caracteres[i];
            caracteres[i] = caracteres[j];
            caracteres[j] = temporal;
        }
        return new String(caracteres);
    }

    private static char elegir(String conjunto) {
        return conjunto.charAt(ALEATORIO.nextInt(conjunto.length()));
    }
}
