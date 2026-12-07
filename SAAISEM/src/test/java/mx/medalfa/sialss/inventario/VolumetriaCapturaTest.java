/*
 * Document   : VolumetriaCapturaTest
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medalfa.saa.model.Volumetria;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VolumetriaCapturaTest {

    private static Map<String, String> con(String... pares) {
        Map<String, String> m = new HashMap<>();
        m.put("conVolumetria", "1");
        for (int i = 0; i < pares.length; i += 2) {
            m.put(pares[i], pares[i + 1]);
        }
        return m;
    }

    @Test
    @DisplayName("Sin marcar 'Agregar volumetría' no se registra nada aunque haya datos")
    void sinMarcar() {
        Map<String, String> m = con("pesoPieza", "2");
        m.remove("conVolumetria");
        assertNull(VolumetriaCaptura.leer(m::get));
    }

    @Test
    @DisplayName("Marcada pero vacía: no se registra")
    void marcadaVacia() {
        Map<String, String> m = con("pesoPieza", "", "altoCaja", " ", "unidadPesoPieza", "kgr");
        assertNull(VolumetriaCaptura.leer(m::get));
    }

    @Test
    @DisplayName("Datos parciales: lo vacío queda en null y la unidad solo donde hay dato")
    void parcial() {
        Map<String, String> m = con("pesoPieza", "0.25", "unidadPesoPieza", "gr", "altoCaja", "30", "anchoCaja", "20",
                "unidadVolCaja", "mm", "unidadPesoCaja", "t");
        Volumetria v = VolumetriaCaptura.leer(m::get);
        assertEquals(0.25, v.getPesoPieza());
        assertEquals("gr", v.getUnidadPesoPieza());
        assertNull(v.getPesoCaja());
        assertNull(v.getUnidadPesoCaja());
        assertEquals(30.0, v.getAltoCaja());
        assertNull(v.getLargoCaja());
        assertEquals("mm", v.getUnidadVolCaja());
        assertNull(v.getUnidadVolPieza());
    }

    @Test
    @DisplayName("Unidad desconocida usa la de por defecto (kg y cm)")
    void unidadDesconocida() {
        Volumetria v = VolumetriaCaptura.leer(con("pesoTarima", "500", "unidadPesoTarima", "libras", "altoTarima", "1",
                "unidadVolTarima", "pies")::get);
        assertEquals("kgr", v.getUnidadPesoTarima());
        assertEquals("cm", v.getUnidadVolTarima());
    }

    @Test
    @DisplayName("Negativos o texto se rechazan con mensaje")
    void invalidos() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> VolumetriaCaptura.leer(con("pesoPieza", "-1")::get));
        assertTrue(e.getMessage().contains("0 a 1,000,000"));
        e = assertThrows(IllegalArgumentException.class, () -> VolumetriaCaptura.leer(con("largoCaja", "abc")::get));
        assertTrue(e.getMessage().contains("no es un número"));
    }
}
