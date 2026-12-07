/*
 * Document   : ClavesTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.cargas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Claves: búsqueda de la clave de Excel en el catálogo")
class ClavesTest {

    private static final Map<String, Integer> CATALOGO = Map.of(
            "0001.1", 1, "0260.02", 2, "0005", 3, "ABC123", 4, "010.000.0104.00", 5);

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource({
        "0001.1, 0001.1",
        "1.10, 0001.1",
        "1.1, 0001.1",
        "260.02, 0260.02",
        "5.00, 0005",
        "5, 0005",
        "abc123, ABC123",
        "' 0005 ', 0005",
        "010.000.0104.00, 010.000.0104.00"
    })
    void resuelveVariantesDeExcel(String escrita, String esperada) {
        assertEquals(esperada, Claves.resolver(escrita, CATALOGO));
    }

    @Test
    void claveInexistenteOVaciaRegresaNull() {
        assertNull(Claves.resolver("9999", CATALOGO));
        assertNull(Claves.resolver("", CATALOGO));
        assertNull(Claves.resolver(null, CATALOGO));
    }

    @ParameterizedTest(name = "normalizar(\"{0}\") = {1}")
    @CsvSource({"1.10, 0001.1", "2.20, 0002.2", "3.30, 0003.3", "12.05, 0012.05", "7.99, 0007", "15, 0015", "012, 012"})
    void normaliza(String entrada, String esperada) {
        assertEquals(esperada, Claves.normalizar(entrada));
    }
}
