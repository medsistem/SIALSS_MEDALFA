package mx.medalfa.sialss.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReglasRedistribucionTest {

    private static final Map<String, Integer> PROYECTOS = Map.of("MDF", 1, "MR", 2, "PPC", 9);

    @Test
    @DisplayName("La ubicación nueva no puede ser la misma de la que sale, por clave (sin importar mayúsculas) o por código de barras")
    void mismaUbicacion() {
        assertNotNull(ReglasRedistribucion.motivoDestino("A1", "A1", "6807", false, "cualquiera"));
        assertNotNull(ReglasRedistribucion.motivoDestino("a1", "A1", "6807", false, "cualquiera"));
        assertNotNull(ReglasRedistribucion.motivoDestino("6807", "A1", "6807", false, "cualquiera"));
        assertTrue(ReglasRedistribucion.motivoDestino(" A1 ", "A1", "6807", false, "x").contains("misma"));
        assertNull(ReglasRedistribucion.motivoDestino("B2", "A1", "6807", false, "cualquiera"));
    }

    @Test
    @DisplayName("Falta la ubicación nueva")
    void sinDestino() {
        assertNotNull(ReglasRedistribucion.motivoDestino("  ", "A1", "1", false, "x"));
        assertNotNull(ReglasRedistribucion.motivoDestino(null, "A1", "1", false, "x"));
    }

    @Test
    @DisplayName("A COVID no va nada, ni de usuarios autorizados")
    void covid() {
        assertNotNull(ReglasRedistribucion.motivoDestino("COVID-1", "A1", "1", false, "GRamirezDi"));
    }

    @Test
    @DisplayName("Conciliación, AT y MERMAREDFRIA solo para los usuarios autorizados; STAT sí para todos")
    void destinosRestringidos() {
        for (String d : List.of("CONCILIACIONINV", "AT", "A-AT-1", "AECONCILIACIONINV", "MERMAREDFRIA")) {
            assertNotNull(ReglasRedistribucion.motivoDestino(d, "B1", "1", false, "otro"), d);
            assertNull(ReglasRedistribucion.motivoDestino(d, "B1", "1", false, "LFuentesEs"), d);
        }
        assertNull(ReglasRedistribucion.motivoDestino("STAT01", "B1", "1", false, "otro"));
    }

    @Test
    @DisplayName("Una clave controlada solo va a ubicaciones de controlado (CONTROLADO, CTR) o CONCILIACIONINV")
    void controlado() {
        assertNotNull(ReglasRedistribucion.motivoDestino("B1", "A1", "1", true, "otro"));
        assertNull(ReglasRedistribucion.motivoDestino("CONTROLADO-2", "A1", "1", true, "otro"));
        assertNull(ReglasRedistribucion.motivoDestino("CTR01", "A1", "1", true, "otro"));
        assertNull(ReglasRedistribucion.motivoDestino("CONCILIACIONINV", "A1", "1", true, "SHernandezMi"));
    }

    @Test
    @DisplayName("Origen: nada sale de MERMA-REDFRIA; ACOPIO / origen 14 y conciliación solo usuarios autorizados; ST-AT sí")
    void origen() {
        assertNotNull(ReglasRedistribucion.motivoOrigen("MERMA-REDFRIA", "1", "SHernandezMi"));
        assertNotNull(ReglasRedistribucion.motivoOrigen("ACOPIO", "1", "otro"));
        assertNull(ReglasRedistribucion.motivoOrigen("ACOPIO", "1", "Aureliano"));
        assertNotNull(ReglasRedistribucion.motivoOrigen("A1", "14", "otro"));
        assertNull(ReglasRedistribucion.motivoOrigen("ST-AT-3", "1", "otro"));
        assertNotNull(ReglasRedistribucion.motivoOrigen("CONCILIACION-INV", "1", "otro"));
        assertNull(ReglasRedistribucion.motivoOrigen("CONCILIACION-INV", "1", "GRamirezDi"));
        assertNull(ReglasRedistribucion.motivoOrigen("2PS01-L1-F1", "1", "otro"));
    }

    @Test
    @DisplayName("Abreviatura del proyecto desde la nomenclatura")
    void abreviatura() {
        assertEquals("MDF", ReglasRedistribucion.abreviatura("MDF-26-"));
        assertEquals("GNKLB", ReglasRedistribucion.abreviatura("gnklb-26-"));
        assertEquals("", ReglasRedistribucion.abreviatura(null));
    }

    @Test
    @DisplayName("Ubicaciones propias de un proyecto: ABR, ABR-APE, ABR-RF y sus nueva_")
    void ubicacionDeProyecto() {
        assertEquals(9, ReglasRedistribucion.proyectoDeUbicacion("PPC", PROYECTOS));
        assertEquals(9, ReglasRedistribucion.proyectoDeUbicacion("nueva_PPC-RF", PROYECTOS));
        assertEquals(2, ReglasRedistribucion.proyectoDeUbicacion("MR-APE", PROYECTOS));
        assertNull(ReglasRedistribucion.proyectoDeUbicacion("2PS01L1F1", PROYECTOS));
        assertNull(ReglasRedistribucion.proyectoDeUbicacion("PPC-X", PROYECTOS));
    }

    @Test
    @DisplayName("Un lote no puede ir a la ubicación de otro proyecto; a la de su proyecto o a una general sí")
    void otroProyecto() {
        assertNotNull(ReglasRedistribucion.motivoProyecto("PPC", 1, "Proyecto_Mdf", PROYECTOS));
        assertTrue(ReglasRedistribucion.motivoProyecto("nueva_MR", 1, "Proyecto_Mdf", PROYECTOS).contains("otro proyecto"));
        assertNull(ReglasRedistribucion.motivoProyecto("PPC-APE", 9, "Proyecto Prueba Claude", PROYECTOS));
        assertNull(ReglasRedistribucion.motivoProyecto("2PS01L1F1", 1, "Proyecto_Mdf", PROYECTOS));
    }

    @Test
    @DisplayName("Avisan por correo las mismas ubicaciones que antes")
    void correo() {
        assertTrue(ReglasRedistribucion.avisaPorCorreo("ONCO", "A1"));
        assertTrue(ReglasRedistribucion.avisaPorCorreo("B1", "CADUCADOS"));
        assertFalse(ReglasRedistribucion.avisaPorCorreo("B1", "A1"));
    }

    @Test
    @DisplayName("La lista de claves quita vacíos y repetidos; los movimientos se leen del JSON")
    void parametros() {
        assertEquals(List.of("0104", "0202"), RedistribucionServlet.claves(" 0104, ,0202,0104"));
        List<RedistribucionVarios.Movimiento> m = RedistribucionServlet.movimientos("[{\"id\":5,\"cantidad\":3,\"destino\":\"B1\"},{\"id\":6,\"cantidad\":1}]");
        assertEquals(new RedistribucionVarios.Movimiento(5, 3, "B1"), m.get(0));
        assertEquals("", m.get(1).destino());
    }

    @Test
    @DisplayName("Merma, destrucción, cuarentena y resguardo piden motivo (por clave o descripción, con o sin acentos)")
    void ubicacionesConMotivo() {
        assertTrue(ReglasRedistribucion.pideMotivo("MERMA", ""));
        assertTrue(ReglasRedistribucion.pideMotivo("MERMA-REDFRIA", "MERMA-REDFRIA"));
        assertTrue(ReglasRedistribucion.pideMotivo("Z9", "Destrucción de insumos"));
        assertTrue(ReglasRedistribucion.pideMotivo("DESTRUCCION", null));
        assertTrue(ReglasRedistribucion.pideMotivo("cuarentena-1", "CUARENTENA"));
        assertTrue(ReglasRedistribucion.pideMotivo("R1", "Resguardo jurídico"));
        assertFalse(ReglasRedistribucion.pideMotivo("2PS01L1F1", "2-PS-01-L1-F1"));
        assertFalse(ReglasRedistribucion.pideMotivo(null, null));
    }

    @Test
    @DisplayName("El motivo es obligatorio, de 5 a 100 letras")
    void motivo() {
        assertTrue(ReglasRedistribucion.motivoInvalido("", "MERMA").contains("escriba el motivo"));
        assertTrue(ReglasRedistribucion.motivoInvalido("   ", "MERMA").contains("escriba el motivo"));
        assertTrue(ReglasRedistribucion.motivoInvalido("roto", "MERMA").contains("al menos 5"));
        assertTrue(ReglasRedistribucion.motivoInvalido("x".repeat(101), "MERMA").contains("máximo es 100"));
        assertNull(ReglasRedistribucion.motivoInvalido("Caja rota en recibo", "MERMA"));
        assertNull(ReglasRedistribucion.motivoInvalido("x".repeat(100), "MERMA"));
    }

    @Test
    @DisplayName("El motivo llega en el JSON de movimientos")
    void motivoEnJson() {
        List<RedistribucionVarios.Movimiento> m = RedistribucionServlet.movimientos(
                "[{\"id\":5,\"cantidad\":3,\"destino\":\"MERMA\",\"motivo\":\"Caja rota\"}]");
        assertEquals(new RedistribucionVarios.Movimiento(5, 3, "MERMA", "Caja rota"), m.get(0));
    }
}
