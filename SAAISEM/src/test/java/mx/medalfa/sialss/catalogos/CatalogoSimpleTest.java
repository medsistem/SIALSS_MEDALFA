/*
 * Document   : CatalogoSimpleTest
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 23/12/2026
 */
package mx.medalfa.sialss.catalogos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Catálogos de Origen y Tipo de medicamento: revisión de lo capturado")
class CatalogoSimpleTest {

    private static final CatalogoSimple ORI = CatalogoSimple.ORIGEN;
    private static final CatalogoSimple TIPO = CatalogoSimple.TIPO_MEDICAMENTO;

    @Test
    void cadaRutaTieneSuCatalogo() {
        assertEquals(ORI, CatalogoSimple.porRuta("/CatalogoOrigen"));
        assertEquals(TIPO, CatalogoSimple.porRuta("/CatalogoTipoMedicamento"));
        assertNull(CatalogoSimple.porRuta("/CatalogoOtro"));
        assertNull(CatalogoSimple.porRuta(null));
    }

    @Test
    void tablasYColumnasFijas() {
        assertEquals("tb_origen", ORI.tabla);
        assertEquals("F_ClaOri", ORI.colClave);
        assertEquals("F_TipOri", ORI.colTipo);
        assertTrue(ORI.tieneTipo());
        assertEquals("tb_tipmed", TIPO.tabla);
        assertEquals("F_TipMed", TIPO.colClave);
        assertFalse(TIPO.tieneTipo());
    }

    @Test
    void limpiaEspaciosYPasaAMayusculas() {
        assertEquals("MATERIAL DE CURACIÓN", CatalogoSimple.limpiar("  material   de curación "));
        assertEquals("", CatalogoSimple.limpiar(null));
    }

    @Test
    void aceptaLosRegistrosQueYaExisten() {
        assertNull(TIPO.revisar("ANTENAS/ACP/EXTENSOR", ""));
        assertNull(TIPO.revisar("MATERIAL DE CURACIÓN", ""));
        assertNull(ORI.revisar("GNKLBA", "ADMINISTRACION"));
    }

    @Test
    void pideDescripcionYTipo() {
        assertEquals("Escriba el origen.", ORI.revisar("", "ADMINISTRACION"));
        assertEquals("Escriba el tipo.", TIPO.revisar("", ""));
        assertEquals("Escriba el tipo de origen.", ORI.revisar("MDF", ""));
    }

    @Test
    void respetaElLargoDeLaColumna() {
        String a50 = "A".repeat(50);
        assertNull(TIPO.revisar(a50, ""));
        assertNotNull(TIPO.revisar(a50 + "B", ""));
        assertNotNull(ORI.revisar("MDF", a50 + "B"));
    }

    @Test
    void rechazaSignosDeCodigo() {
        assertNotNull(TIPO.revisar("EQUIPO'; DROP", ""));
        assertNotNull(TIPO.revisar("<SCRIPT>", ""));
        assertNotNull(ORI.revisar("MDF", "ADMIN\"X"));
    }

    @Test
    void elOrigen100EsReservadoYNoCuentaParaLaSiguiente() {
        assertTrue(ORI.esReservada(100));
        assertFalse(ORI.esReservada(5));
        assertEquals(6, ORI.siguiente(5));
        assertEquals(1, ORI.siguiente(0));
        assertEquals(101, ORI.siguiente(99));
    }

    @Test
    void elTipoDeMedicamentoNoTieneReservada() {
        assertNull(TIPO.claveReservada);
        assertFalse(TIPO.esReservada(100));
        assertEquals(100, TIPO.siguiente(99));
        assertEquals(2525, TIPO.siguiente(2524));
    }
}
