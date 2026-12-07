/*
 * Document   : ExcelCamposTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.cargas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Validación de celdas de Excel en las cargas")
class ExcelCamposTest {

    @ParameterizedTest(name = "fecha \"{0}\"")
    @ValueSource(strings = {"2026-03-05", "2026-3-5", "05/03/2026", "5/3/2026", "05-03-2026"})
    void fechasAceptadas(String v) {
        List<String> mal = new ArrayList<>();
        assertEquals(LocalDate.of(2026, 3, 5), Excel.fecha(v, "caducidad", true, mal));
        assertTrue(mal.isEmpty(), mal::toString);
    }

    @ParameterizedTest(name = "fecha inválida \"{0}\"")
    @ValueSource(strings = {"31/02/2026", "2026/03/05", "marzo", "13/13/2026"})
    void fechasRechazadas(String v) {
        List<String> mal = new ArrayList<>();
        assertNull(Excel.fecha(v, "caducidad", true, mal));
        assertEquals(1, mal.size());
        assertTrue(mal.get(0).contains("no es una fecha"));
    }

    @Test
    void fechaObligatoriaVacia() {
        List<String> mal = new ArrayList<>();
        assertNull(Excel.fecha("", "caducidad", true, mal));
        assertEquals(List.of("falta caducidad"), mal);
        List<String> opcional = new ArrayList<>();
        assertNull(Excel.fecha("", "caducidad", false, opcional));
        assertTrue(opcional.isEmpty());
    }

    @ParameterizedTest(name = "cantidad \"{0}\" = {1}")
    @CsvSource({"10, 10", "10.0, 10", "'1,000', 1000", "2147483647, 2147483647"})
    void cantidadesAceptadas(String v, int esperada) {
        List<String> mal = new ArrayList<>();
        assertEquals(esperada, Excel.cantidad(v, "piezas", mal));
        assertTrue(mal.isEmpty(), mal::toString);
    }

    @ParameterizedTest(name = "cantidad inválida \"{0}\"")
    @ValueSource(strings = {"0", "-5", "1.5", "abc", "", "99999999999"})
    void cantidadesRechazadas(String v) {
        List<String> mal = new ArrayList<>();
        assertEquals(0, Excel.cantidad(v, "piezas", mal));
        assertEquals(1, mal.size());
    }

    @ParameterizedTest(name = "sinDecimalCero(\"{0}\") = {1}")
    @CsvSource({"5.0, 5", "5.00, 5", "-3.0, -3", "5.10, 5.10", "ABC, ABC"})
    void quitaDecimalCero(String v, String esperado) {
        assertEquals(esperado, Excel.sinDecimalCero(v));
    }

    @Test
    void textoRecortadoYLargoMaximo() {
        List<String> mal = new ArrayList<>();
        assertEquals("BAXTER MEXICO", Campos.texto("  BAXTER   MEXICO ", 20, "marca", mal));
        assertTrue(mal.isEmpty());
        assertNull(Campos.texto("   ", 20, "marca", mal));
        Campos.texto("X".repeat(21), 20, "marca", mal);
        assertEquals(List.of("marca pasa de 20 caracteres"), mal);
    }

    @Test
    void textoObligatorio() {
        List<String> mal = new ArrayList<>();
        assertNull(Campos.obligatorio(null, 10, "RFC", mal));
        assertEquals(List.of("falta RFC"), mal);
        assertEquals("-", Campos.oGuion(null));
    }

    @Test
    void textosDeCuantos() {
        assertEquals("1 renglón", Texto.cuantos(1, "renglón", "renglones"));
        assertEquals(String.format("%,d", 1250) + " piezas", Texto.cuantos(1250, "pieza", "piezas"));
    }
}
