/*
 * Document   : AreaUsuarioTest
 * Created on : 04/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.usuarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class AreaUsuarioTest {

    @ParameterizedTest(name = "\"{0}\" → {1}")
    @CsvSource({"10, 10", "' 3 ', 3", "0, 0", "999, 999"})
    @DisplayName("El área se lee como número")
    void numero(String valor, int esperado) {
        assertEquals(esperado, AreaUsuario.numero(valor));
    }

    @ParameterizedTest(name = "\"{0}\" no es un área")
    @NullAndEmptySource
    @ValueSource(strings = {"1000", "-1", "10 OR 1=1", "RECIBO", "1.5"})
    @DisplayName("Texto que no es número de área se rechaza")
    void noEsArea(String valor) {
        assertNull(AreaUsuario.numero(valor));
    }
}
