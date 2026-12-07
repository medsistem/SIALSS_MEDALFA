/*
 * Document   : RangoTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.tablero;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Dashboard: periodo, comparación y tipo")
class RangoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 24);

    @Test
    void sinFechasSonLosUltimos30Dias() {
        Rango r = Rango.de(null, "", HOY);
        assertEquals(LocalDate.of(2026, 10, 26), r.desde());
        assertEquals(HOY, r.hasta());
        assertEquals(30, r.dias());
        assertFalse(r.porMes());
    }

    @Test
    void periodoAnteriorDelMismoLargo() {
        Rango r = Rango.de("2026-11-01", "2026-11-30", HOY);
        Rango a = r.anterior();
        assertEquals(LocalDate.of(2026, 10, 2), a.desde());
        assertEquals(LocalDate.of(2026, 10, 31), a.hasta());
        assertEquals(r.dias(), a.dias());
    }

    @Test
    void graficaPorMesDesde63Dias() {
        assertFalse(Rango.de("2026-01-01", "2026-03-03", HOY).porMes());   // 62 días
        assertTrue(Rango.de("2026-01-01", "2026-03-04", HOY).porMes());    // 63 días
    }

    @Test
    void unSoloDia() {
        assertEquals(1, Rango.de("2026-11-24", "2026-11-24", HOY).dias());
    }

    @ParameterizedTest(name = "{0} a {1}: {2}")
    @CsvSource({
        "2026-11-30, 2026-11-01, La fecha inicial no puede ser posterior a la final.",
        "2024-01-01, 2026-11-24, El periodo puede ser de hasta 2 años.",
        "01/11/2026, 2026-11-24, La fecha inicial no es válida.",
        "2026-11-01, 2026-02-30, La fecha final no es válida."
    })
    void rechazos(String desde, String hasta, String mensaje) {
        assertEquals(mensaje, assertThrows(IllegalArgumentException.class, () -> Rango.de(desde, hasta, HOY)).getMessage());
    }

    @Test
    void tipoDeTablero() {
        assertEquals(TableroDao.Tipo.ENTRADAS, TableroDao.Tipo.de("entradas"));
        assertEquals(TableroDao.Tipo.SALIDAS, TableroDao.Tipo.de("SALIDAS"));
        assertNull(TableroDao.Tipo.de("todo"));
        assertNull(TableroDao.Tipo.de(null));
        assertEquals(-1, TableroDao.Tipo.SALIDAS.signo);
    }

    @Test
    void consultaParametrizadaSinRedistribucion() {
        String sql = TableroDao.desde(7);
        assertTrue(sql.contains("F_ConMov NOT IN (1000, 1001)"));
        assertTrue(sql.endsWith("AND l.F_Proyecto = ?"));
        assertFalse(TableroDao.desde(null).contains("F_Proyecto"));
    }

    @Test
    void numerosDelJson() {
        assertEquals(15L, TableroDao.numero("15"));
        assertEquals(15L, TableroDao.numero("15.00"));
        assertEquals(15.5, TableroDao.numero("15.50"));
        assertEquals(0, TableroDao.numero(null));
    }
}
