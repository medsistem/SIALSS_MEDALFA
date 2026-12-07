/*
 * Document   : ReglasTransferenciaTest
 * Created on : 07/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReglasTransferenciaTest {

    private static final Map<String, Integer> PROYECTOS = Map.of("MDF", 1, "MR", 2, "PPC", 9);

    @Test
    @DisplayName("El proyecto nuevo debe existir y ser distinto del actual")
    void proyecto() {
        assertTrue(ReglasTransferencia.motivoProyecto(1, 7, null).contains("no existe"));
        assertTrue(ReglasTransferencia.motivoProyecto(1, 1, "Proyecto_Mdf").contains("ya es del proyecto"));
        assertNull(ReglasTransferencia.motivoProyecto(1, 9, "Proyecto Prueba Claude"));
    }

    @Test
    @DisplayName("La clave debe estar en el catálogo del proyecto nuevo")
    void catalogo() {
        assertTrue(ReglasTransferencia.motivoCatalogo(false, "0104", "MR").contains("no está en el catálogo del proyecto MR"));
        assertNull(ReglasTransferencia.motivoCatalogo(true, "0104", "MR"));
    }

    @Test
    @DisplayName("No puede quedar en una ubicación propia de otro proyecto; sí en una general o del proyecto nuevo")
    void ubicacion() {
        assertTrue(ReglasTransferencia.motivoUbicacion("MDF", 9, "PPC", PROYECTOS).contains("otro proyecto"));
        assertTrue(ReglasTransferencia.motivoUbicacion("nueva_MDF-RF", 9, "PPC", PROYECTOS).contains("otro proyecto"));
        assertNull(ReglasTransferencia.motivoUbicacion("PPC-APE", 9, "PPC", PROYECTOS));
        assertNull(ReglasTransferencia.motivoUbicacion("2PS01L1F1", 9, "PPC", PROYECTOS));
    }

    @Test
    @DisplayName("El motivo es obligatorio, de 5 a 100 letras")
    void motivo() {
        assertTrue(ReglasTransferencia.motivoInvalido(null).contains("falta el motivo"));
        assertTrue(ReglasTransferencia.motivoInvalido("  ").contains("falta el motivo"));
        assertTrue(ReglasTransferencia.motivoInvalido("abc").contains("al menos 5"));
        assertTrue(ReglasTransferencia.motivoInvalido("x".repeat(101)).contains("máximo es 100"));
        assertNull(ReglasTransferencia.motivoInvalido("Préstamo autorizado por dirección"));
    }

    @Test
    @DisplayName("Conceptos del kardex: salida 60 y entrada 9")
    void conceptos() {
        assertEquals(60, ReglasTransferencia.CONCEPTO_SALIDA);
        assertEquals(9, ReglasTransferencia.CONCEPTO_ENTRADA);
    }

    @Test
    @DisplayName("Los movimientos se leen del JSON; sin destino = la misma ubicación")
    void json() {
        List<TransferenciaProyectos.Movimiento> m = TransferenciaServlet.movimientos(
                "[{\"id\":5,\"cantidad\":3,\"proyecto\":9,\"destino\":\"\",\"motivo\":\"Préstamo\"},{\"id\":6,\"cantidad\":1,\"proyecto\":2}]");
        assertEquals(new TransferenciaProyectos.Movimiento(5, 3, 9, "", "Préstamo"), m.get(0));
        assertEquals("", m.get(1).destino());
        assertEquals("", m.get(1).motivo());
    }
}
