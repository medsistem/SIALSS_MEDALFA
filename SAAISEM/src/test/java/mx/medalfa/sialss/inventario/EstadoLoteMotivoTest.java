/*
 * Document   : EstadoLoteMotivoTest
 * Created on : 16/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package mx.medalfa.sialss.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EstadoLoteMotivoTest {

    @ParameterizedTest
    @DisplayName("EL-08 Motivo obligatorio al bloquear, liberar o cambiar de bloqueo")
    @CsvSource({"1, 6, false", "1, 4, true", "4, 1, true", "4, 22, true"})
    void motivo(int anterior, int nuevo, boolean pide) {
        assertEquals(pide, EstadoLoteServlet.pideMotivo(List.of(1, 6, 7, 8, 9, 10, 18, 19), anterior, nuevo));
    }
}
