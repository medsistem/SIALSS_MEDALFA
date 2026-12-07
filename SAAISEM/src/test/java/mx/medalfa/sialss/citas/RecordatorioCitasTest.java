/*
 * Document   : RecordatorioCitasTest
 * Created on : 04/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.citas;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalTime;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RecordatorioCitasTest {

    @Test
    @DisplayName("Sin valor en el .env el recordatorio es para el área 10 RECIBO")
    void areasPorDefecto() {
        assertEquals(Set.of("10"), RecordatorioCitas.areas(null));
        assertEquals(Set.of("10"), RecordatorioCitas.areas("  "));
    }

    @Test
    @DisplayName("Varias áreas separadas por coma, con espacios")
    void variasAreas() {
        assertEquals(Set.of("10", "3", "13"), RecordatorioCitas.areas(" 10, 3 ,13,"));
    }

    @Test
    @DisplayName("El área del usuario se compara sin espacios; sin área no aplica")
    void aplica() {
        assertEquals(true, RecordatorioCitas.aplica("10"));
        assertEquals(true, RecordatorioCitas.aplica(" 10 "));
        assertEquals(false, RecordatorioCitas.aplica("1"));
        assertEquals(false, RecordatorioCitas.aplica(null));
    }

    @ParameterizedTest(name = "{0} con cita {1}-{2}: {3}")
    @CsvSource({
        "08:00, 09:00, 10:00, Próxima",
        "09:00, 09:00, 10:00, En curso",
        "09:59, 09:00, 10:00, En curso",
        "10:00, 09:00, 10:00, Pasó",
        "16:30, 09:00, 10:00, Pasó"
    })
    @DisplayName("Situación de la cita según la hora actual")
    void situacion(String ahora, String inicio, String fin, String esperado) {
        assertEquals(esperado, RecordatorioCitas.situacion(inicio, fin, LocalTime.parse(ahora)));
    }
}
