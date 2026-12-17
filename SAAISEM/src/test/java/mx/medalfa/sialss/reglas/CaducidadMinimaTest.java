/*
 * Document   : CaducidadMinimaTest
 * Created on : 16/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package mx.medalfa.sialss.reglas;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CaducidadMinimaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    @ParameterizedTest
    @DisplayName("CM-01 IMSS 12/8 y BIRMEX 12/9: con y sin carta canje, en el día exacto y un día antes")
    @CsvSource({
        "12, 8, 2027-12-16, false, true", "12, 8, 2027-12-15, false, false", "12, 8, 2027-12-15, true, true",
        "12, 8, 2027-08-16, true, true", "12, 8, 2027-08-15, true, false", "12, 8, 2027-08-16, false, false",
        "12, 9, 2027-09-16, true, true", "12, 9, 2027-09-15, true, false", "12, , 2027-12-15, true, false"})
    void limites(int meses, Integer canje, LocalDate caducidad, boolean carta, boolean acepta) {
        String m = CaducidadMinima.motivo(new CaducidadMinima.Regla(meses, canje), HOY, caducidad, carta, "0104", "L1");
        assertEquals(acepta, m == null, m);
    }

    @Test
    @DisplayName("CM-02 Sin regla no se revisa; con regla, una caducidad inválida se rechaza")
    void sinRegla() {
        assertNull(CaducidadMinima.motivo(null, HOY, HOY, false, "0104", "L1"));
        assertTrue(CaducidadMinima.motivo(new CaducidadMinima.Regla(12, 8), HOY, null, true, "0104", "L1").contains("caducidad válida"));
    }

    @Test
    @DisplayName("CM-03 El aviso pide la carta solo cuando la carta lo resuelve")
    void aviso() {
        CaducidadMinima.Regla r = new CaducidadMinima.Regla(12, 8);
        assertTrue(CaducidadMinima.motivo(r, HOY, HOY.plusMonths(10), false, "0104", "L1").contains("guarde primero la carta canje"));
        assertTrue(CaducidadMinima.motivo(r, HOY, HOY.plusMonths(2), false, "0104", "L1").endsWith("o 8 con carta canje."));
    }

    @ParameterizedTest
    @DisplayName("CM-04 Fechas aaaa-mm-dd y dd/mm/aaaa")
    @ValueSource(strings = {"2027-02-28", "28/02/2027", "2027-2-28", "28/2/2027", " 2027-02-28 00:00:00 "})
    void fechas(String t) {
        assertEquals(LocalDate.of(2027, 2, 28), CaducidadMinima.fecha(t));
    }

    @ParameterizedTest
    @DisplayName("CM-05 Fechas que no existen")
    @ValueSource(strings = {"", "30/02/2027", "2027-02-30", "2027-13-01", "abc"})
    void fechasMalas(String t) {
        assertNull(CaducidadMinima.fecha(t));
    }

    @ParameterizedTest
    @DisplayName("CM-06 Meses capturados que no se aceptan")
    @ValueSource(strings = {"0", "61", "-1", "1.5", "doce", "100"})
    void mesesMalos(String t) {
        assertThrows(IllegalArgumentException.class, () -> ReglasProyectoServlet.meses(t));
    }

    @Test
    @DisplayName("CM-07 Meses vacíos o de 1 a 60, y la carta canje solo puede bajar el mínimo")
    void mesesBuenos() {
        assertNull(ReglasProyectoServlet.meses(" "));
        assertEquals(12, ReglasProyectoServlet.meses(" 12 "));
        assertThrows(IllegalArgumentException.class, () -> ReglasProyectoServlet.validar(null, 8));
        assertThrows(IllegalArgumentException.class, () -> ReglasProyectoServlet.validar(12, 12));
        assertDoesNotThrow(() -> ReglasProyectoServlet.validar(12, 8));
        assertDoesNotThrow(() -> ReglasProyectoServlet.validar(null, null));
    }

    @Test
    @DisplayName("CM-08 El aviso no puede cerrar el script")
    void script() {
        assertEquals("L\\'\\u003C/script>", CaducidadMinima.paraScript("L'</script>"));
    }
}
