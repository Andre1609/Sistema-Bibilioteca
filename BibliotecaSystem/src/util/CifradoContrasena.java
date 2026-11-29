package util;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class CifradoContrasena {
    private static final String PREFIJO = "enc:v1:";
    private static final String VARIABLE_CLAVE = "BIBLIOTECA_CLAVE_CIFRADO";
    private static final byte[] SAL = "biblioteca-utp-sal".getBytes(StandardCharsets.UTF_8);
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static SecretKey clave;

    private CifradoContrasena() {
    }

    public static boolean estaCifrada(String valor) {
        return valor != null && valor.startsWith(PREFIJO);
    }

    public static String cifrar(String textoPlano) {
        try {
            byte[] iv = new byte[IV_BYTES];
            ALEATORIO.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, obtenerClave(), new GCMParameterSpec(TAG_BITS, iv));
            byte[] cifrado = cipher.doFinal(textoPlano.getBytes(StandardCharsets.UTF_8));
            byte[] unido = new byte[iv.length + cifrado.length];
            System.arraycopy(iv, 0, unido, 0, iv.length);
            System.arraycopy(cifrado, 0, unido, iv.length, cifrado.length);
            return PREFIJO + Base64.getEncoder().encodeToString(unido);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo cifrar la contraseña.", e);
        }
    }

    public static String descifrar(String almacenada) {
        if (!estaCifrada(almacenada)) {
            return almacenada;
        }
        try {
            byte[] unido = Base64.getDecoder().decode(almacenada.substring(PREFIJO.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, obtenerClave(),
                new GCMParameterSpec(TAG_BITS, unido, 0, IV_BYTES));
            byte[] plano = cipher.doFinal(unido, IV_BYTES, unido.length - IV_BYTES);
            return new String(plano, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException(
                "No se pudo descifrar la contraseña. Verifique la clave de cifrado.", e);
        }
    }

    public static boolean coincide(String ingresada, String almacenada) {
        if (ingresada == null || almacenada == null) {
            return false;
        }
        String esperada = descifrar(almacenada);
        return MessageDigest.isEqual(
            ingresada.getBytes(StandardCharsets.UTF_8),
            esperada.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static synchronized SecretKey obtenerClave() throws GeneralSecurityException {
        if (clave == null) {
            String frase = System.getenv(VARIABLE_CLAVE);
            if (frase == null || frase.isBlank()) {
                throw new IllegalStateException(
                    "Debe configurar la variable de entorno " + VARIABLE_CLAVE + ".");
            }
            SecretKeyFactory fabrica = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] bytes = fabrica
                .generateSecret(new PBEKeySpec(frase.toCharArray(), SAL, 65536, 256))
                .getEncoded();
            clave = new SecretKeySpec(bytes, "AES");
        }
        return clave;
    }
}
