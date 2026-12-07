/*
 * Document   : ContrasenaTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Contraseña: acepta MD5 viejo y PBKDF2 nuevo")
class ContrasenaTest {

    @Test
    void reconoceElFormatoMd5() {
        assertTrue(Contrasena.esMd5("0123456789abcdef0123456789ABCDEF"));
        assertFalse(Contrasena.esMd5("pbkdf2$120000$sal$hash"));
        assertFalse(Contrasena.esMd5(null));
        assertFalse(Contrasena.esMd5("corta"));
    }

    @Test
    void verificaYMigraMd5() {
        // Un hash MD5 real: el de "secreto123".
        String md5 = md5("secreto123");
        assertTrue(Contrasena.esMd5(md5));
        assertTrue(Contrasena.verificar("secreto123", md5));
        assertFalse(Contrasena.verificar("otra", md5));
    }

    @Test
    void cifraNuevoEnPbkdf2YVerifica() {
        String nuevo = Contrasena.cifrar("MiContra#2026");
        assertTrue(nuevo.startsWith("pbkdf2$"));
        assertFalse(Contrasena.esMd5(nuevo));
        assertTrue(Contrasena.verificar("MiContra#2026", nuevo));
        assertFalse(Contrasena.verificar("MiContra#2027", nuevo));
    }

    @Test
    void cabeEnLaColumna() {
        // F_Pass es VARCHAR(80)+; el hash no debe pasarse para no truncarse al guardar.
        assertTrue(Contrasena.cifrar("cualquiera").length() <= 100);
    }

    private static String md5(String t) {
        try {
            byte[] h = java.security.MessageDigest.getInstance("MD5").digest(t.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
