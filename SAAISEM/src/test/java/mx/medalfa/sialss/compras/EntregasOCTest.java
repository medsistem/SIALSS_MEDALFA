/*
 * Document   : EntregasOCTest
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.compras;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EntregasOCTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(value = {"1,1", "10,10", "5,5", "0,1", "11,1", "-3,1", "abc,1", "'',1", "NULL,1"}, nullValues = "NULL")
    @DisplayName("Número de entregas: 1 a 10; lo demás vale 1")
    void entregas(String valor, int esperado) {
        assertEquals(esperado, EntregasOC.entregas(valor));
    }

    @Test
    @DisplayName("Primera entrega a tiempo: sin avisos")
    void primeraATiempo() {
        EntregasOC.Estado e = EntregasOC.evaluar(2, Set.of(), "R-1", HOY.plusDays(3), HOY);
        assertTrue(e.avisos().isEmpty());
        assertTrue(e.remisionNueva());
        assertFalse(e.excede());
    }

    @Test
    @DisplayName("Remisión nueva que rebasa las entregas programadas")
    void excede() {
        EntregasOC.Estado e = EntregasOC.evaluar(2, Set.of("R-1", "R-2"), "r-3", HOY, HOY);
        assertTrue(e.excede());
        assertEquals(1, e.avisos().size());
        assertTrue(e.avisos().get(0).contains("serían 3"));
    }

    @Test
    @DisplayName("Una remisión ya registrada no cuenta como entrega nueva")
    void mismaRemision() {
        EntregasOC.Estado e = EntregasOC.evaluar(2, Set.of("R-1", "R-2"), "R-2", HOY, HOY);
        assertFalse(e.excede());
        assertFalse(e.remisionNueva());
    }

    @Test
    @DisplayName("Fecha de entrega vencida: aviso de retraso con días")
    void retraso() {
        EntregasOC.Estado e = EntregasOC.evaluar(3, Set.of(), "R-1", HOY.minusDays(5), HOY);
        assertEquals(5, e.diasRetraso());
        assertTrue(e.avisos().get(0).contains("5 días de retraso"));
    }
}
