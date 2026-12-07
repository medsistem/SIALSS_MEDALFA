/*
 * Document   : ParecidosTest
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.cargas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Parecidos: nombres iguales o parecidos en catálogos")
class ParecidosTest {

    private static Parecidos marcas(String... nombres) {
        Parecidos p = new Parecidos(false);
        for (String n : nombres) {
            p.agregar(n);
        }
        return p;
    }

    @ParameterizedTest(name = "\"{0}\" es igual a BAXTER")
    @ValueSource(strings = {"BAXTER", "baxter", "Báxter", "BAX TER", "  baxter.  "})
    void igualesSinAcentosMayusculasNiEspacios(String nombre) {
        Parecidos.Coincidencia c = marcas("BAXTER").buscar(nombre);
        assertNotNull(c);
        assertTrue(c.exacta());
        assertEquals("BAXTER", c.nombre());
    }

    @Test
    void unaLetraDistintaEsParecido() {
        Parecidos.Coincidencia c = marcas("PISA FARMACEUTICA").buscar("PIZA FARMACEUTICA");
        assertNotNull(c);
        assertFalse(c.exacta());
        assertEquals("se parece a la marca \"PISA FARMACEUTICA\"", c.motivo("la marca"));
    }

    @Test
    void distintosNumerosNoSonElMismo() {
        assertNull(marcas("PARACETAMOL 500 MG").buscar("PARACETAMOL 750 MG"));
    }

    @Test
    void nombresCortosSoloSiSonIguales() {
        assertNull(marcas("ABC").buscar("ABD"));
    }

    @Test
    void proveedorIgnoraRazonSocial() {
        Parecidos p = new Parecidos(true);
        p.agregar("Distribuidora Médica S.A. de C.V.");
        Parecidos.Coincidencia c = p.buscar("DISTRIBUIDORA MEDICA SA DE CV");
        assertNotNull(c);
        assertTrue(c.exacta());
        assertNotNull(p.buscar("Distribuidora Medica, S. de R.L."));
    }

    @Test
    void nombreVacioNoCoincide() {
        assertNull(marcas("BAXTER").buscar("  "));
        assertNull(marcas("BAXTER").buscar(null));
    }

    @ParameterizedTest(name = "{0} letras -> {1} permitidas")
    @CsvSource({"3, 0", "4, 1", "19, 1", "20, 2", "35, 3"})
    void letrasPermitidas(int largo, int permitidas) {
        assertEquals(permitidas, Parecidos.permitidas(largo));
    }
}
