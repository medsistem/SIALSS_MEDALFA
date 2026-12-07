/*
 * Document   : EntradaTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Entrada: rechaza parámetros con signos de SQL")
class EntradaTest {

    @ParameterizedTest(name = "seguro: \"{0}\"")
    @ValueSource(strings = {"0104", "0260.02", "LOTE-123/A", "15/03/2026", "PARACETAMOL 500 MG", "", "  "})
    void valoresLegitimosSonSeguros(String v) {
        assertTrue(Entrada.seguro(v));
    }

    @Test
    void nullEsSeguro() {
        assertTrue(Entrada.seguro(null));
    }

    @ParameterizedTest(name = "inseguro: \"{0}\"")
    @ValueSource(strings = {
        "x' OR '1'='1",
        "1'; DROP TABLE z;--",
        "a\" OR \"1\"=\"1",
        "c\\",
        "d; DELETE",
        "e-- comentario",
        "f/* bloque */",
        "g*/"
    })
    void detectaInyeccion(String v) {
        assertFalse(Entrada.seguro(v));
    }
}
