/*
 * Document   : Contrasena
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 17/12/2026
 */
package mx.medalfa.sialss.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Contraseña de inicio de sesión. El sistema guardaba la contraseña en MD5 sin sal (débil ante robo de la tabla);
 * ahora se guarda con el mismo cifrado del PIN (PBKDF2-HMAC-SHA256 con sal por usuario, ver {@link Pin}).
 * <p>
 * La migración es automática y sin interrumpir: {@link #verificar} acepta las contraseñas viejas (MD5) y las nuevas
 * (PBKDF2). Cuando un usuario entra con una contraseña que todavía está en MD5, el login la vuelve a guardar cifrada
 * con {@link #cifrar}. Así, sin pedir a nadie que la cambie, las contraseñas pasan a PBKDF2 conforme la gente entra.
 */
public final class Contrasena {

    private Contrasena() {
    }

    public static final int MINIMO = 8;
    public static final int MAXIMO = 16;

    /** Reglas de una contraseña nueva: de 8 a 16 caracteres, con una mayúscula y un número. */
    public static boolean cumpleReglas(String nueva) {
        return nueva != null && nueva.length() >= MINIMO && nueva.length() <= MAXIMO
                && nueva.matches(".*[A-Z].*") && nueva.matches(".*[0-9].*");
    }

    /** ¿El valor guardado está en el formato MD5 viejo (32 dígitos hexadecimales)? */
    public static boolean esMd5(String guardado) {
        return guardado != null && guardado.length() == 32 && guardado.matches("[0-9a-fA-F]{32}");
    }

    /** Cifra una contraseña para guardarla (PBKDF2 con sal, como el PIN). */
    public static String cifrar(String contrasena) {
        return Pin.cifrar(contrasena);
    }

    /** ¿La contraseña coincide con lo guardado? Acepta el MD5 viejo y el PBKDF2 nuevo. */
    public static boolean verificar(String contrasena, String guardado) {
        if (contrasena == null || guardado == null) {
            return false;
        }
        if (esMd5(guardado)) {
            return md5(contrasena).equalsIgnoreCase(guardado);
        }
        return Pin.verificar(contrasena, guardado);
    }

    private static String md5(String texto) {
        try {
            byte[] h = MessageDigest.getInstance("MD5").digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(32);
            for (byte b : h) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
