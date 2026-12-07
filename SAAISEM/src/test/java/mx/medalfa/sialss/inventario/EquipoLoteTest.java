/*
 * Document   : EquipoLoteTest
 * Created on : 04/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Alta de lote (Captura Movimiento): qué lotes se tratan como equipo. */
class EquipoLoteTest {

    @ParameterizedTest(name = "tipo {0}, proyecto \"{1}\" → equipo {2}")
    @CsvSource(nullValues = "NULO", value = {
        "2504, Proyecto_Mdf, false",
        "2505, Proyecto_Mdf, false",
        "2506, Proyecto_Mdf, true",
        "2511, IMSS Anestesia, true",
        "2504, TI, true",
        "2505, ' ti ', true",
        "NULO, TI, true",
        "NULO, Proyecto_Mdf, false",
        "'', NULO, false",
        "' 2504 ', NULO, false"
    })
    @DisplayName("Equipo si el proyecto es TI o la clave no es medicamento ni material de curación")
    void esEquipo(String tipo, String proyecto, boolean esperado) {
        assertEquals(esperado, EquipoDao.esEquipo(tipo, proyecto));
    }
}
