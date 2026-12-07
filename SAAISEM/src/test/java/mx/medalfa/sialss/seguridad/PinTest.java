/*
 * Document   : PinTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Corre con los valores por defecto (PIN de 6 dígitos): Surefire apunta sialss.env a un archivo vacío. */
@DisplayName("PIN: reglas y cifrado")
class PinTest {

    @Test
    void digitosPorDefecto() {
        assertEquals(6, Pin.digitos());
    }

    @ParameterizedTest(name = "PIN válido {0}")
    @ValueSource(strings = {"482915", "100200", "908172"})
    void pinesValidos(String pin) {
        assertNull(Pin.problema(pin));
    }

    @ParameterizedTest(name = "PIN inválido \"{0}\"")
    @ValueSource(strings = {"", "12345", "1234567", "12a456", "111111", "123456", "654321", "890123", "321098"})
    void pinesInvalidos(String pin) {
        assertNotNull(Pin.problema(pin));
    }

    @Test
    void pinNulo() {
        assertNotNull(Pin.problema(null));
    }

    @Test
    void cifraConSalYVerifica() {
        String a = Pin.cifrar("482915");
        String b = Pin.cifrar("482915");
        assertTrue(a.startsWith("pbkdf2$"));
        assertFalse(a.contains("482915"), "el PIN no debe quedar en claro");
        assertNotEquals(a, b, "cada cifrado lleva sal distinta");
        assertTrue(Pin.verificar("482915", a));
        assertFalse(Pin.verificar("482916", a));
        assertFalse(Pin.verificar("482915", "basura"));
        assertFalse(Pin.verificar("482915", null));
    }
}
