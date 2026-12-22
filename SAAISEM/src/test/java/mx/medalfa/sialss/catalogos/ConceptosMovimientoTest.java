/*
 * Document   : ConceptosMovimientoTest
 * Created on : 22/12/2026
 * Author     : sistemas_cedis
 * Updated on : 22/12/2026
 */
package mx.medalfa.sialss.catalogos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.medalfa.sialss.catalogos.ConceptosMovimiento.Tipo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Conceptos de movimiento: entradas 1-49, salidas 50-100, movimientos 1000+")
class ConceptosMovimientoTest {

    @Test
    void cadaClaveCaeEnSuTipo() {
        assertEquals(Tipo.ENTRADA, ConceptosMovimiento.tipo(1));
        assertEquals(Tipo.ENTRADA, ConceptosMovimiento.tipo(49));
        assertEquals(Tipo.SALIDA, ConceptosMovimiento.tipo(50));
        assertEquals(Tipo.SALIDA, ConceptosMovimiento.tipo(100));
        assertEquals(Tipo.MOVIMIENTO, ConceptosMovimiento.tipo(1000));
        assertEquals(Tipo.MOVIMIENTO, ConceptosMovimiento.tipo(5002));
    }

    @Test
    void fueraDeRangoNoTieneTipo() {
        assertNull(ConceptosMovimiento.tipo(0));
        assertNull(ConceptosMovimiento.tipo(-3));
        assertNull(ConceptosMovimiento.tipo(101));
        assertNull(ConceptosMovimiento.tipo(999));
    }

    @Test
    void rangosEnTexto() {
        assertEquals("1 a 49", Tipo.ENTRADA.rango());
        assertEquals("50 a 100", Tipo.SALIDA.rango());
        assertEquals("1000 en adelante", Tipo.MOVIMIENTO.rango());
        assertEquals(Tipo.SALIDA, Tipo.porCodigo("salidas"));
        assertNull(Tipo.porCodigo("otros"));
        assertNull(Tipo.porCodigo(null));
    }

    @Test
    void claveCapturada() {
        assertEquals(12, ConceptosMovimiento.clave(" 12 "));
        assertNull(ConceptosMovimiento.clave("0"));
        assertNull(ConceptosMovimiento.clave("-5"));
        assertNull(ConceptosMovimiento.clave("1a"));
        assertNull(ConceptosMovimiento.clave("1234567890"));
        assertNull(ConceptosMovimiento.clave(null));
    }

    @Test
    void revisionAceptaLoCorrecto() {
        assertNull(ConceptosMovimiento.revisar(Tipo.ENTRADA, "24", "ENTRADA POR PRUEBA"));
        assertNull(ConceptosMovimiento.revisar(Tipo.SALIDA, "100", "SALIDA / BAJA"));
        assertNull(ConceptosMovimiento.revisar(Tipo.MOVIMIENTO, "1002", "REDISTRIBUCION (TARIMA)"));
    }

    @Test
    void revisionRechazaClaveDeOtroTipo() {
        String m = ConceptosMovimiento.revisar(Tipo.ENTRADA, "51", "X");
        assertEquals("La clave 51 no es de entradas (claves 1 a 49); es de salidas.", m);
        m = ConceptosMovimiento.revisar(Tipo.MOVIMIENTO, "500", "X");
        assertTrue(m.contains("101 a 999 no se usan"), m);
        m = ConceptosMovimiento.revisar(Tipo.SALIDA, "49", "X");
        assertTrue(m.contains("50 a 100"), m);
    }

    @Test
    void revisionRechazaFaltantesYTexto() {
        assertTrue(ConceptosMovimiento.revisar(null, "1", "X").startsWith("Elija"));
        assertTrue(ConceptosMovimiento.revisar(Tipo.ENTRADA, "", "X").startsWith("Escriba la clave"));
        assertEquals("Escriba la descripción.", ConceptosMovimiento.revisar(Tipo.ENTRADA, "24", ""));
        assertTrue(ConceptosMovimiento.revisar(Tipo.ENTRADA, "24", "A".repeat(61)).contains("60"));
        assertTrue(ConceptosMovimiento.revisar(Tipo.ENTRADA, "24", "X'; DROP").contains("solo admite"));
    }

    @Test
    void limpiaComoSeGuarda() {
        assertEquals("ENTRADA POR AJUSTE", ConceptosMovimiento.limpiar("  entrada   por ajuste "));
        assertEquals("", ConceptosMovimiento.limpiar(null));
    }
}
