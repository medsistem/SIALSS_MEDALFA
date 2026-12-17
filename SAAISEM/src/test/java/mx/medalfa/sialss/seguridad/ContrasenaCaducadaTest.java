/*
 * Document   : ContrasenaCaducadaTest
 * Created on : 17/12/2026
 * Author     : sistemas_cedis
 * Updated on : 17/12/2026
 */
package mx.medalfa.sialss.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Contraseña caducada: plazo, pantallas permitidas y reglas")
class ContrasenaCaducadaTest {

    @Test
    void plazoDe90Dias() {
        assertFalse(PoliticaSesion.contrasenaCaducada(0));
        assertFalse(PoliticaSesion.contrasenaCaducada(90));
        assertTrue(PoliticaSesion.contrasenaCaducada(91));
        assertTrue(PoliticaSesion.contrasenaCaducada(null));
    }

    @Test
    void cadaAccesoTieneSuPantalla() {
        assertEquals("Password/EditaPasswordUsuario.jsp", PoliticaSesion.paginaCambio(Acceso.ALMACEN));
        assertEquals("Password/EditaPasswordUsuario.jsp", PoliticaSesion.paginaCambio(Acceso.AUDITORIA));
        assertEquals("Password/EditaPasswordUsuarioCompras.jsp", PoliticaSesion.paginaCambio(Acceso.COMPRAS));
    }

    @ParameterizedTest(name = "{0} {1} action={2}: {3}")
    @CsvSource({
        "/Password/EditaPasswordUsuario.jsp, GET, , true",
        "/EditaPassword, POST, ActualizarPass, true",
        "/EditaPassword, GET, ActualizarPass, false",
        "/EditaPassword, POST, Modifica, false",
        "/EditaPassword, POST, Actualizar, false",
        "/EditaPassword, POST, , false",
        "/main_menu.jsp, GET, , false",
        "/Altas, POST, ActualizarPass, false",
        "/Password/EditaPasswordUsuarioCompras.jsp, GET, , false"})
    void soloSeAtiendeElCambio(String ruta, String metodo, String accion, boolean permitida) {
        assertEquals(permitida, PoliticaSesion.permitidaConCambioPendiente(Acceso.ALMACEN, ruta, metodo, accion));
    }

    @ParameterizedTest(name = "aceptada, caso {index}")
    @ValueSource(strings = {"Abcdefg1", "ABCDEFGH12345678", "Con espacio 1"})
    void cumplen(String nueva) {
        assertTrue(Contrasena.cumpleReglas(nueva));
    }

    @ParameterizedTest(name = "rechazada, caso {index}")
    @ValueSource(strings = {"", "Abcdef1", "ABCDEFGH123456789", "abcdefg1", "Abcdefgh"})
    void noCumplen(String nueva) {
        assertFalse(Contrasena.cumpleReglas(nueva));
    }

    @Test
    void nulaNoCumple() {
        assertFalse(Contrasena.cumpleReglas(null));
    }
}
