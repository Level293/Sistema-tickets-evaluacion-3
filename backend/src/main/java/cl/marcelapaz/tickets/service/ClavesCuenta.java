package cl.marcelapaz.tickets.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

final class ClavesCuenta {
    private static final int ITERACIONES = 600_000;
    private static final SecureRandom AZAR = new SecureRandom();
    private static final Base64.Encoder CODIFICADOR = Base64.getUrlEncoder().withoutPadding();

    private ClavesCuenta() { }

    static String aleatoria(int tamanio) {
        return CODIFICADOR.encodeToString(bytesAleatorios(tamanio));
    }

    static String hashClave(String clave) {
        byte[] sal = bytesAleatorios(16);
        return CODIFICADOR.encodeToString(sal) + "." + CODIFICADOR.encodeToString(derivar(clave, sal));
    }

    static boolean verificaClave(String clave, String hash) {
        String[] partes = hash.split("\\.", 2);
        var decodificador = Base64.getUrlDecoder();
        return MessageDigest.isEqual(
                derivar(clave, decodificador.decode(partes[0])), decodificador.decode(partes[1]));
    }

    static String hashToken(String token) {
        try {
            return CODIFICADOR.encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static boolean iguales(String esperado, String recibido) {
        return recibido != null && MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),
                recibido.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] bytesAleatorios(int tamanio) {
        byte[] bytes = new byte[tamanio];
        AZAR.nextBytes(bytes);
        return bytes;
    }

    private static byte[] derivar(String clave, byte[] sal) {
        var parametros = new PBEKeySpec(clave.toCharArray(), sal, ITERACIONES, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(parametros).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            parametros.clearPassword();
        }
    }
}
