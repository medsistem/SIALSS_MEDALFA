/*
 * Document   : ReglasInventarioTest
 * Created on : 08/12/2026
 * Author     : sistemas_cedis
 * Updated on : 08/12/2026
 */
package mx.medalfa.sialss.inventario.fisico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Inventario físico y cíclico: reglas")
class ReglasInventarioTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 8);

    @Test
    @DisplayName("Todo el almacén es inventario total; los demás criterios son cíclicos")
    void tipo() {
        assertEquals("TOTAL", ReglasInventario.tipo("TODO"));
        assertEquals("CICLICO", ReglasInventario.tipo("UBICACION"));
        assertEquals("CICLICO", ReglasInventario.tipo("ABC"));
    }

    @Test
    @DisplayName("El plan pide criterio, descripción, fecha no pasada, tolerancia y el filtro de su criterio")
    void plan() {
        assertNull(ReglasInventario.motivoPlan("TODO", List.of(), "Inventario anual", 0, 0, HOY, HOY));
        assertTrue(ReglasInventario.motivoPlan("OTRO", List.of(), "Inventario anual", 0, 0, HOY, HOY).contains("criterio"));
        assertTrue(ReglasInventario.motivoPlan("TODO", List.of(), "Inv", 0, 0, HOY, HOY).contains("descripción"));
        assertTrue(ReglasInventario.motivoPlan("TODO", List.of(), "Inventario anual", -1, 0, HOY, HOY).contains("tolerancia"));
        assertTrue(ReglasInventario.motivoPlan("TODO", List.of(), "Inventario anual", 0, 0, HOY.minusDays(1), HOY).contains("anterior a hoy"));
        assertTrue(ReglasInventario.motivoPlan("TODO", List.of(), "Inventario anual", 0, 0, null, HOY).contains("fecha"));
        assertTrue(ReglasInventario.motivoPlan("UBICACION", List.of(), "Cíclico pasillo", 0, 0, HOY, HOY).contains("prefijo"));
        assertNull(ReglasInventario.motivoPlan("UBICACION", List.of("MDE-3"), "Cíclico pasillo", 0, 0, HOY, HOY));
        assertTrue(ReglasInventario.motivoPlan("CLAVE", List.of(), "Cíclico claves", 0, 0, HOY, HOY).contains("clave"));
        assertTrue(ReglasInventario.motivoPlan("ABC", List.of("D"), "Cíclico ABC", 0, 0, HOY, HOY).contains("clases"));
        assertNull(ReglasInventario.motivoPlan("ABC", List.of("A", "B"), "Cíclico ABC", 0, 0, HOY, HOY));
        assertTrue(ReglasInventario.motivoPlan("AZAR", List.of(), "Muestra semanal", 0, 0, HOY, HOY).contains("al azar"));
        assertNull(ReglasInventario.motivoPlan("AZAR", List.of(), "Muestra semanal", 0, 20, HOY, HOY));
    }

    @Test
    @DisplayName("El filtro se separa por comas, punto y coma o renglones, sin vacíos, repetidos ni caracteres raros")
    void separar() {
        assertEquals(List.of("MDE-3", "PS7-L3", "MD-P"), ReglasInventario.separar(" mde-3, PS7-L3;\n\nMD-P, mde-3 "));
        assertEquals(List.of("010.000.0104.00"), ReglasInventario.separar("010.000.0104.00, ' OR 1=1 --"));
        assertTrue(ReglasInventario.separar(null).isEmpty());
    }

    @Test
    @DisplayName("El prefijo escapa % y _ para el LIKE")
    void prefijoLike() {
        assertEquals("MDE-3%", ReglasInventario.prefijoLike("MDE-3"));
        assertEquals("A\\_B\\%%", ReglasInventario.prefijoLike("A_B%"));
    }

    @Test
    @DisplayName("Segundo conteo solo si la diferencia pasa la tolerancia")
    void segundoConteo() {
        assertFalse(ReglasInventario.pideSegundoConteo(10, 10, 0));
        assertTrue(ReglasInventario.pideSegundoConteo(10, 9, 0));
        assertFalse(ReglasInventario.pideSegundoConteo(10, 8, 2));
        assertTrue(ReglasInventario.pideSegundoConteo(10, 13, 2));
        assertTrue(ReglasInventario.pideSegundoConteo(0, 5, 0));
    }

    @Test
    @DisplayName("El valor final es el segundo conteo si lo hay; si no, el primero")
    void valorFinal() {
        assertEquals(7, ReglasInventario.valorFinal(7, null));
        assertEquals(9, ReglasInventario.valorFinal(7, 9));
        assertEquals(0, ReglasInventario.valorFinal(7, 0));
        assertNull(ReglasInventario.valorFinal(null, null));
    }

    @Test
    @DisplayName("El segundo conteo lo hace otra persona")
    void segundoContador() {
        assertTrue(ReglasInventario.motivoSegundoContador("dotor", "DOTOR").contains("otra persona"));
        assertNull(ReglasInventario.motivoSegundoContador("dotor", "jperez"));
        assertNull(ReglasInventario.motivoSegundoContador(null, "jperez"));
    }

    @Test
    @DisplayName("Cantidades de 0 en adelante y motivo de 5 a 200 letras")
    void cantidadYMotivo() {
        assertNull(ReglasInventario.motivoCantidad(0));
        assertTrue(ReglasInventario.motivoCantidad(-1).contains("negativa"));
        assertTrue(ReglasInventario.motivoCantidad(10_000_000).contains("grande"));
        assertTrue(ReglasInventario.motivoTexto(" abc ").contains("motivo"));
        assertNull(ReglasInventario.motivoTexto("Conteo cíclico semanal"));
        assertTrue(ReglasInventario.motivoTexto("x".repeat(201)).contains("motivo"));
    }

    @Test
    @DisplayName("ABC por rotación: A hasta el 80 %, B hasta el 95 %, C el resto y las claves sin salidas")
    void abc() {
        Map<String, Long> piezas = new LinkedHashMap<>();
        // Total 1,000: A1 abre (0 %), B1 empieza en 80 %, B2 en 90 %, C1 en 95 %, C2 en 98 %, C3 sin salidas.
        piezas.put("C1", 30L);
        piezas.put("A1", 800L);
        piezas.put("B2", 50L);
        piezas.put("B1", 100L);
        piezas.put("C2", 20L);
        piezas.put("C3", 0L);
        Map<String, Character> r = ReglasInventario.clasificarAbc(piezas);
        assertEquals(List.of("A1", "B1", "B2", "C1", "C2", "C3"), List.copyOf(r.keySet()));
        assertEquals('A', r.get("A1"));
        assertEquals('B', r.get("B1"));
        assertEquals('B', r.get("B2"));
        assertEquals('C', r.get("C1"));
        assertEquals('C', r.get("C2"));
        assertEquals('C', r.get("C3"));
        assertEquals('C', ReglasInventario.clasificarAbc(Map.of("X", 0L)).get("X"));
    }

    @Test
    @DisplayName("Frecuencia de conteo: A 30 días, B 90, C 180; lo nunca contado ya toca")
    void frecuencia() {
        assertEquals(30, ReglasInventario.frecuenciaDias('A'));
        assertEquals(90, ReglasInventario.frecuenciaDias('B'));
        assertEquals(180, ReglasInventario.frecuenciaDias('C'));
        assertTrue(ReglasInventario.vencido('A', null, HOY));
        assertTrue(ReglasInventario.vencido('A', HOY.minusDays(30), HOY));
        assertFalse(ReglasInventario.vencido('A', HOY.minusDays(29), HOY));
        assertFalse(ReglasInventario.vencido('C', HOY.minusDays(100), HOY));
        assertEquals(HOY.plusDays(90), ReglasInventario.vence('B', HOY));
    }

    @Test
    @DisplayName("Exactitud = lotes sin diferencia entre lotes contados, con un decimal")
    void exactitud() {
        assertEquals(100.0, ReglasInventario.exactitud(0, 0));
        assertEquals(95.0, ReglasInventario.exactitud(20, 19));
        assertEquals(66.7, ReglasInventario.exactitud(3, 2));
    }
}
