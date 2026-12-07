/*
 * Document   : RegistroSanitarioCapturaTest
 * Created on : 04/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Registro sanitario opcional de la Entrada manual y automática. */
class RegistroSanitarioCapturaTest {

    private static Map<String, String> leer(String... pares) {
        Map<String, String> p = new HashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            p.put(pares[i], pares[i + 1]);
        }
        return RegistroSanitarioCaptura.leer(p::get);
    }

    @Test
    @DisplayName("Sin la casilla no se lee nada aunque haya datos")
    void sinCasilla() {
        assertNull(leer("rsNumero", "123M2020 SSA"));
        assertNull(leer("conRegistroSanitario", "0", "rsNumero", "123M2020 SSA"));
    }

    @Test
    @DisplayName("Con la casilla y todo vacío no se guarda nada")
    void todoVacio() {
        assertNull(leer("conRegistroSanitario", "1", "rsNumero", "  ", "rsTitular", ""));
    }

    @Test
    @DisplayName("Los vacíos se omiten y el texto se recorta")
    void soloLlenos() {
        Map<String, String> d = leer("conRegistroSanitario", "1", "rsNumero", "  123M2020   SSA ", "rsPrincipio", "Paracetamol",
                "rsFabricante", "");
        assertEquals(Map.of("F_RegSanitario", "123M2020 SSA", "F_PrincipioActivo", "Paracetamol"), d);
    }

    @Test
    @DisplayName("Los ocho datos van a su columna")
    void ochoColumnas() {
        Map<String, String> d = leer("conRegistroSanitario", "1", "rsNumero", "A", "rsDenDistintiva", "B", "rsDenGenerica", "C",
                "rsComplemento", "D", "rsPrincipio", "E", "rsFabricante", "F", "rsTipo", "Genérico", "rsTitular", "H");
        assertEquals(8, d.size());
        assertEquals("Genérico", d.get("F_TipoMedicamento"));
        assertEquals("H", d.get("F_Titular"));
        assertEquals("D", d.get("F_Complemento"));
    }

    @Test
    @DisplayName("Un dato más largo que su columna se rechaza con el nombre del campo")
    void largo() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> leer("conRegistroSanitario", "1", "rsPrincipio", "x".repeat(46)));
        assertTrue(e.getMessage().contains("Principio activo"), e.getMessage());
        assertEquals(1, leer("conRegistroSanitario", "1", "rsPrincipio", "x".repeat(45)).size());
    }
}
