/*
 * Document   : UbicacionesTest
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.catalogos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UbicacionesTest {

    private static final Ubicaciones.Catalogos CAT = new Ubicaciones.Catalogos(
            Map.of(1, "ALMACEN MEDICAMENTO", 6, "RECIBO"), Map.of(1, "AEROPUERTO"), Map.of(0, "SUSPENDIDO", 1, "NORMAL", 16, "CUARENTENA"));

    private static Ubicaciones.Captura captura(String clave, String desc, String tipo, String bodega, String estatus,
            String clasif, String seccion, String posicion, String nivel, String letra, String temporal) {
        return new Ubicaciones.Captura(clave, desc, tipo, bodega, estatus, clasif, seccion, posicion, nivel, letra, temporal);
    }

    @Test
    void minimoConValoresPorOmision() {
        List<String> mal = new ArrayList<>();
        Ubicaciones.Ubicacion u = Ubicaciones.revisar(captura(" A01-N1 ", "", "1", "1", "", "", "", "", "", "", ""), CAT, mal);
        assertTrue(mal.isEmpty(), mal.toString());
        assertEquals("A01-N1", u.clave());
        assertEquals("A01-N1", u.descripcion(), "descripción vacía = la clave");
        assertEquals(Ubicaciones.ESTATUS_NORMAL, u.estatus());
        assertEquals(Ubicaciones.CLASIFICACION_RECIBO, u.clasificacion());
        assertNull(u.seccion());
        assertNull(u.nivel());
        assertNull(u.posicion());
        assertFalse(u.temporal());
    }

    @Test
    void completaConNumerosDeExcel() {
        List<String> mal = new ArrayList<>();
        Ubicaciones.Ubicacion u = Ubicaciones.revisar(captura("nueva_X", "  RECIBO   X ", "6.0", "1.0", "16", "3", "MDA", "12.0", "2", "L1", "sí"), CAT, mal);
        assertTrue(mal.isEmpty(), mal.toString());
        assertEquals("nueva_X", u.clave(), "la clave conserva mayúsculas y minúsculas");
        assertEquals("RECIBO X", u.descripcion());
        assertEquals(6, u.tipo());
        assertEquals(16, u.estatus());
        assertEquals(3, u.clasificacion());
        assertEquals(12, u.posicion());
        assertEquals(2, u.nivel());
        assertEquals("L1", u.letra());
        assertTrue(u.temporal());
    }

    @Test
    void obligatorios() {
        List<String> mal = new ArrayList<>();
        assertNull(Ubicaciones.revisar(captura("", "", "", "", "", "", "", "", "", "", ""), CAT, mal));
        assertEquals(List.of("falta la clave de la ubicación", "falta el tipo de ubicación", "falta la bodega"), mal);
    }

    @Test
    void claveConEspaciosAcentosOLarga() {
        for (String mala : new String[]{"A 01", "AÑO1", "A/01", "ABCDEFGHIJKLMNOPQRSTU"}) {
            List<String> mal = new ArrayList<>();
            assertNull(Ubicaciones.revisar(captura(mala, "", "1", "1", "", "", "", "", "", "", ""), CAT, mal), mala);
            assertEquals(1, mal.size(), mala + " " + mal);
        }
        List<String> mal = new ArrayList<>();
        assertNotNull(Ubicaciones.revisar(captura("ABCDEFGHIJKLMNOPQRST", "", "1", "1", "", "", "", "", "", "", ""), CAT, mal),
                "20 caracteres sí entran (tb_factura.F_Ubicacion es varchar(20))");
    }

    @Test
    void catalogosQueNoExisten() {
        List<String> mal = new ArrayList<>();
        assertNull(Ubicaciones.revisar(captura("A1", "", "9", "2", "99", "4", "", "", "", "", ""), CAT, mal));
        assertEquals(List.of("el tipo de ubicación 9 no existe en su catálogo", "la bodega 2 no existe en su catálogo",
                "el estatus 99 no existe en su catálogo", "la clasificación 4 no existe en su catálogo"), mal);
    }

    @Test
    void numerosFueraDeRangoYTemporal() {
        List<String> mal = new ArrayList<>();
        assertNull(Ubicaciones.revisar(captura("A1", "", "1", "1", "", "", "SECCION-LARGA", "-1", "256", "", "TAL VEZ"), CAT, mal));
        assertEquals(4, mal.size(), mal.toString());
        assertTrue(mal.get(0).startsWith("la sección pasa de 10"));
        assertTrue(mal.get(1).startsWith("la posición (-1)"));
        assertTrue(mal.get(2).startsWith("el nivel (256)"));
        assertTrue(mal.get(3).startsWith("temporal (TAL VEZ)"));
    }

    @Test
    void siNo() {
        List<String> mal = new ArrayList<>();
        for (String si : new String[]{"SI", "Sí", "s", "1", "1.0", "VERDADERO"}) {
            assertTrue(Ubicaciones.siNo(si, mal), si);
        }
        for (String no : new String[]{"", null, "NO", "n", "0", "falso"}) {
            assertFalse(Ubicaciones.siNo(no, mal), String.valueOf(no));
        }
        assertTrue(mal.isEmpty());
    }

    @Test
    void diferenciasParaElLog() {
        Ubicaciones.Ubicacion a = new Ubicaciones.Ubicacion("A1", "A1", 5, 1, 1, 1, 1, null, null, 1, "L1", false);
        Ubicaciones.Ubicacion b = new Ubicaciones.Ubicacion("A1", "A1", 5, 1, 1, 0, 1, "S", null, 1, "L1", false);
        assertEquals("estatus 1 → 0; sección (vacío) → S", Ubicaciones.diferencias(a, b));
        assertEquals("", Ubicaciones.diferencias(a, a));
    }
}
