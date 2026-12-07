/*
 * Document   : ReglasCitaTest
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.citas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import mx.medalfa.sialss.citas.ReglasCita.Ocupado;
import mx.medalfa.sialss.citas.ReglasCita.Opcion;
import mx.medalfa.sialss.citas.ReglasCita.Vehiculo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReglasCitaTest {

    private static final Set<LocalDate> SIN = Set.of();
    private static final List<Vehiculo> VEHICULOS = List.of(
            new Vehiculo(4, "Tráiler", 120, null),
            new Vehiculo(1, "Camioneta de hasta 1 tonelada", 30, 1500),
            new Vehiculo(3, "Camión rabón o tórton", 90, 15000),
            new Vehiculo(2, "Camioneta de 3.5 toneladas", 60, 5000));

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    private static LocalTime t(String s) {
        return LocalTime.parse(s);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"2026-01-01, Año Nuevo", "2026-02-02, Día de la Constitución", "2026-03-16, Natalicio de Benito Juárez",
            "2026-05-01, Día del Trabajo", "2026-09-16, Día de la Independencia", "2026-11-16, Día de la Revolución",
            "2026-12-25, Navidad", "2027-02-01, Día de la Constitución", "2030-10-01, Transmisión del Poder Ejecutivo"})
    @DisplayName("Feriados oficiales de la Ley Federal del Trabajo (lunes móviles incluidos)")
    void feriados(LocalDate fecha, String nombre) {
        assertEquals(nombre, ReglasCita.feriado(fecha));
        assertFalse(ReglasCita.habil(fecha, SIN));
    }

    @Test
    @DisplayName("Hábil: lunes a viernes sin feriados ni días inhábiles capturados")
    void habiles() {
        assertTrue(ReglasCita.habil(d("2026-12-01"), SIN));            // martes
        assertFalse(ReglasCita.habil(d("2026-12-05"), SIN));           // sábado
        assertFalse(ReglasCita.habil(d("2026-12-06"), SIN));           // domingo
        assertFalse(ReglasCita.habil(d("2026-12-02"), Set.of(d("2026-12-02"))));
        assertNull(ReglasCita.feriado(d("2026-10-01")));
        assertEquals(d("2026-12-07"), ReglasCita.siguienteHabil(d("2026-12-05"), SIN));
        assertEquals(d("2026-12-04"), ReglasCita.anteriorHabil(d("2026-12-06"), SIN));
        assertEquals(d("2026-12-28"), ReglasCita.siguienteHabil(d("2026-12-25"), SIN));
    }

    @ParameterizedTest(name = "entrega {0} de 5 → {1}")
    @CsvSource({"1, 2026-12-03", "2, 2026-12-07", "3, 2026-12-07", "4, 2026-12-09", "5, 2026-12-11"})
    @DisplayName("Las entregas se reparten entre la fecha de la OC y su fecha de entrega, en días hábiles")
    void reparto(int numero, LocalDate esperada) {
        assertEquals(esperada, ReglasCita.fechaObjetivo(d("2026-12-01"), d("2026-12-11"), d("2026-12-15"), 5, numero, SIN));
    }

    @Test
    @DisplayName("Si el día que toca es inhábil y pasarlo al siguiente rebasa el vencimiento, se adelanta al hábil anterior")
    void noRebasaVencimiento() {
        assertEquals(d("2026-12-11"), ReglasCita.fechaObjetivo(d("2026-12-01"), d("2026-12-12"), d("2026-12-12"), 1, 1, SIN));
        // Con margen hasta el vencimiento sí pasa al lunes.
        assertEquals(d("2026-12-14"), ReglasCita.fechaObjetivo(d("2026-12-01"), d("2026-12-12"), d("2026-12-18"), 1, 1, SIN));
        // Una sola entrega cae en la fecha de entrega.
        assertEquals(d("2026-12-10"), ReglasCita.fechaObjetivo(d("2026-12-01"), d("2026-12-10"), null, 1, 1, SIN));
    }

    @Test
    @DisplayName("Duración en bloques de 30 minutos y vehículo sugerido por piezas")
    void duracionYVehiculo() {
        assertEquals(30, ReglasCita.minutos(10));
        assertEquals(60, ReglasCita.minutos(45));
        assertEquals(120, ReglasCita.minutos(120));
        assertEquals(540, ReglasCita.minutos(900));
        assertEquals("Camioneta de hasta 1 tonelada", ReglasCita.vehiculoSugerido(VEHICULOS, 800).nombre());
        assertEquals("Camioneta de 3.5 toneladas", ReglasCita.vehiculoSugerido(VEHICULOS, 1501).nombre());
        assertEquals("Camión rabón o tórton", ReglasCita.vehiculoSugerido(VEHICULOS, 15000).nombre());
        assertEquals("Tráiler", ReglasCita.vehiculoSugerido(VEHICULOS, 40000).nombre());
        assertEquals(200, ReglasCita.piezasPorEntrega(1000, 5));
        assertEquals(334, ReglasCita.piezasPorEntrega(1000, 3));
        assertEquals(0, ReglasCita.piezasPorEntrega(-5, 3));
    }

    @Test
    @DisplayName("Horario de 8:00 a 17:00: un tráiler (2 h) puede empezar a más tardar a las 15:00")
    void horario() {
        assertTrue(ReglasCita.dentroDeHorario(t("08:00"), 120));
        assertTrue(ReglasCita.dentroDeHorario(t("15:00"), 120));
        assertFalse(ReglasCita.dentroDeHorario(t("15:30"), 120));
        assertFalse(ReglasCita.dentroDeHorario(t("07:30"), 30));
        assertFalse(ReglasCita.dentroDeHorario(t("09:15"), 30));
        assertTrue(ReglasCita.dentroDeHorario(t("16:30"), 30));
        assertEquals(t("09:30"), ReglasCita.siguienteBloque(t("09:10")));
        assertEquals(t("09:30"), ReglasCita.siguienteBloque(t("09:30")));
    }

    @Test
    @DisplayName("Dos citas se cruzan solo si se enciman; terminar cuando empieza la otra no es cruce")
    void cruces() {
        List<Ocupado> dia = List.of(new Ocupado(1, d("2026-12-03"), t("10:00"), t("12:00"), "OC-1"));
        assertEquals(1, ReglasCita.cruces(dia, t("11:30"), t("12:00"), null).size());
        assertEquals(1, ReglasCita.cruces(dia, t("09:00"), t("13:00"), null).size());
        assertTrue(ReglasCita.cruces(dia, t("08:00"), t("10:00"), null).isEmpty());
        assertTrue(ReglasCita.cruces(dia, t("12:00"), t("12:30"), null).isEmpty());
        assertTrue(ReglasCita.cruces(dia, t("10:00"), t("12:00"), 1).isEmpty(), "al reprogramar no choca consigo misma");
    }

    @Test
    @DisplayName("Recomienda la hora de la OC si está libre; si no, el primer hueco del día sin cruzar")
    void recomienda() {
        List<Ocupado> oc = List.of(new Ocupado(1, d("2026-12-03"), t("10:00"), t("11:00"), "OC-1"));
        List<Opcion> l = ReglasCita.recomendar(d("2026-12-03"), t("10:00"), 120, oc, SIN, d("2026-12-01"), t("09:00"), 6, null);
        assertEquals(new Opcion(d("2026-12-03"), t("08:00"), t("10:00")), l.get(0));
        assertTrue(l.stream().allMatch(o -> ReglasCita.cruces(oc, o.inicio(), o.fin(), null).isEmpty() || !o.fecha().equals(d("2026-12-03"))));
        List<Opcion> libre = ReglasCita.recomendar(d("2026-12-04"), t("10:00"), 120, oc, SIN, d("2026-12-01"), t("09:00"), 6, null);
        assertEquals(t("10:00"), libre.get(0).inicio());
        assertTrue(l.size() <= 6);
    }

    @Test
    @DisplayName("Día lleno → el siguiente hábil; hoy → solo horarios que no han pasado; nunca en fin de semana")
    void diaLlenoYHoy() {
        List<Ocupado> lleno = List.of(new Ocupado(1, d("2026-12-04"), t("08:00"), t("17:00"), "OC-1"));
        List<Opcion> l = ReglasCita.recomendar(d("2026-12-04"), null, 30, lleno, SIN, d("2026-12-01"), t("09:00"), 3, null);
        assertEquals(d("2026-12-07"), l.get(0).fecha());
        List<Opcion> hoy = ReglasCita.recomendar(d("2026-11-20"), null, 30, List.of(), SIN, d("2026-12-01"), t("09:10"), 1, null);
        assertEquals(new Opcion(d("2026-12-01"), t("09:30"), t("10:00")), hoy.get(0));
        List<Opcion> tarde = ReglasCita.recomendar(d("2026-12-04"), null, 120, List.of(), SIN, d("2026-12-04"), t("16:00"), 1, null);
        assertEquals(d("2026-12-07"), tarde.get(0).fecha());
    }
}
