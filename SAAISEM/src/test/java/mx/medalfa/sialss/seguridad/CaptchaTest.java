/*
 * Document   : CaptchaTest
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CaptchaTest {

    /** Sesión mínima (getAttribute / setAttribute / removeAttribute) sin contenedor. */
    private static HttpSession sesion(Map<String, Object> m) {
        return (HttpSession) Proxy.newProxyInstance(CaptchaTest.class.getClassLoader(), new Class<?>[]{HttpSession.class},
                (p, metodo, args) -> switch (metodo.getName()) {
                    case "getAttribute" -> m.get((String) args[0]);
                    case "setAttribute" -> m.put((String) args[0], args[1]);
                    case "removeAttribute" -> m.remove((String) args[0]);
                    default -> null;
                });
    }

    private static String codigo(Map<String, Object> m) {
        String g = (String) m.get(Captcha.ATRIBUTO);
        return g.substring(0, g.indexOf('|'));
    }

    @Test
    @DisplayName("La imagen es un PNG y el código tiene 5 caracteres sin confundibles")
    void imagen() throws Exception {
        Map<String, Object> m = new HashMap<>();
        byte[] png = Captcha.generar(sesion(m));
        assertEquals((byte) 0x89, png[0]);
        assertEquals('P', png[1]);
        String c = codigo(m);
        assertEquals(5, c.length());
        assertTrue(c.chars().allMatch(ch -> Captcha.LETRAS.indexOf(ch) >= 0));
        assertFalse(c.matches(".*[01OIL].*"));
    }

    @Test
    @DisplayName("Correcto sin importar mayúsculas ni espacios, y de un solo uso")
    void correctoUnaVez() throws Exception {
        Map<String, Object> m = new HashMap<>();
        HttpSession s = sesion(m);
        Captcha.generar(s);
        String c = codigo(m);
        assertTrue(Captcha.verificar(s, " " + c.toLowerCase() + " "));
        assertNull(m.get(Captcha.ATRIBUTO));
        assertFalse(Captcha.verificar(s, c));
    }

    @Test
    @DisplayName("Incorrecto, vacío, sin sesión o vencido se rechaza y borra el código")
    void incorrecto() throws Exception {
        Map<String, Object> m = new HashMap<>();
        HttpSession s = sesion(m);
        Captcha.generar(s);
        assertFalse(Captcha.verificar(s, "ZZZZZ1"));
        assertNull(m.get(Captcha.ATRIBUTO));
        assertFalse(Captcha.verificar(null, "ABCDE"));
        Captcha.generar(s);
        assertFalse(Captcha.verificar(s, null));
        m.put(Captcha.ATRIBUTO, "ABCDE|" + (System.currentTimeMillis() - 1));
        assertFalse(Captcha.verificar(s, "ABCDE"));
    }
}
