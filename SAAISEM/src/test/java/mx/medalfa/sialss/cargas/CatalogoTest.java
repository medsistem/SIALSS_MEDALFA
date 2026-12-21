/*
 * Document   : CatalogoTest
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.cargas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CatalogoTest {

    private static Catalogo tipos() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("2504", "MEDICAMENTO");
        m.put("2505", "MATERIAL DE CURACIÓN");
        m.put("2523", "EQUIPOS MEDICOS");
        return Catalogo.de(m);
    }

    private static Catalogo proyectos() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("1", "Proyecto_Mdf");
        m.put("2", "Medica_Renacer");
        m.put("4", "IMSS Anestesia");
        m.put("7", "THOMASANT ISEMYM");
        m.put("8", "THOMASANT ISEMYM"); // nombre repetido: hay que escribir el número
        return Catalogo.de(m);
    }

    @Test
    void aceptaNumeroOpcionYNombre() {
        Catalogo t = tipos();
        assertEquals("2504", t.id("2504"));
        assertEquals("2504", t.id("2504.0"));
        assertEquals("2504", t.id("2504 - MEDICAMENTO"));
        assertEquals("2504", t.id("  2504  -  medicamento "));
        assertEquals("2505", t.id("material de curacion"));
        assertEquals("2505", t.id("Material   de Curación"));
    }

    @Test
    void elNumeroGanaAunqueElNombreNoCoincida() {
        assertEquals("2523", tipos().id("2523 - OTRO NOMBRE"));
    }

    @Test
    void loQueNoExisteQuedaSinNumero() {
        Catalogo t = tipos();
        assertNull(t.id(""));
        assertNull(t.id(null));
        assertNull(t.id("9999"));
        assertNull(t.id("9999 - MEDICAMENTO X"));
        assertNull(t.id("JARABE"));
    }

    @Test
    void nombreRepetidoPideElNumero() {
        Catalogo p = proyectos();
        assertNull(p.id("THOMASANT ISEMYM"));
        assertEquals("8", p.id("8 - THOMASANT ISEMYM"));
    }

    @Test
    void opcionesNumeroGuionNombre() {
        assertEquals(List.of("2504 - MEDICAMENTO", "2505 - MATERIAL DE CURACIÓN", "2523 - EQUIPOS MEDICOS"), tipos().opciones());
        assertEquals("1 - Proyecto_Mdf", proyectos().opcion("1"));
        assertEquals("99", proyectos().opcion("99"));
        assertEquals("Nuevo", Catalogo.opcion("Nuevo", ""));
    }

    @Test
    void variosValores() {
        Catalogo p = proyectos();
        assertEquals("1,4", p.varios("1 - Proyecto_Mdf, IMSS Anestesia"));
        assertEquals("1,2", p.varios("1,2"));
        assertEquals("4", p.varios("IMSS Anestesia"));
        assertEquals("2,NO EXISTE", p.varios("Medica_Renacer; NO EXISTE"));
    }

    @Test
    void normalizarCambiaSoloLoQueReconoce() {
        List<Excel.Renglon> r = new ArrayList<>();
        r.add(new Excel.Renglon(2, new String[]{"A", "2504 - MEDICAMENTO", "1 - Proyecto_Mdf, 2"}));
        r.add(new Excel.Renglon(3, new String[]{"B", "JARABE", "Medica_Renacer"}));
        tipos().normalizar(r, 1);
        proyectos().normalizarVarios(r, 2);
        assertEquals("2504", r.get(0).v()[1]);
        assertEquals("1,2", r.get(0).v()[2]);
        assertEquals("JARABE", r.get(1).v()[1]);
        assertEquals("2", r.get(1).v()[2]);
    }

    @Test
    void normalizarNumerosNoBuscaPorNombre() {
        List<Excel.Renglon> r = new ArrayList<>();
        r.add(new Excel.Renglon(2, new String[]{"2504 - MEDICAMENTO"}));
        r.add(new Excel.Renglon(3, new String[]{"MEDICAMENTO"}));
        tipos().normalizarNumeros(r, 0);
        assertEquals("2504", r.get(0).v()[0]);
        assertEquals("MEDICAMENTO", r.get(1).v()[0]);
    }

    @Test
    void elEjemploConNombresSigueSiendoEjemplo() {
        String[][] ejemplo = {{"CLAVE-EJEMPLO", "2504", "1", "1,2"}};
        assertTrue(Excel.esEjemplo(new String[]{"CLAVE-EJEMPLO", "2504 - MEDICAMENTO", "1 - MDF", "1 - Proyecto_Mdf, 2 - Medica_Renacer"},
                ejemplo, Set.of()));
        assertTrue(Excel.esEjemplo(new String[]{"CLAVE-EJEMPLO", "2504", "1", "1,2"}, ejemplo, Set.of()));
        assertFalse(Excel.esEjemplo(new String[]{"CLAVE-EJEMPLO", "2505 - MATERIAL", "1", "1,2"}, ejemplo, Set.of()));
        assertFalse(Excel.esEjemplo(new String[]{"CLAVE-EJEMPLO", "25040", "1", "1,2"}, ejemplo, Set.of()));
        // nombres con coma (razón social, descripción con paréntesis)
        String[][] oc = {{"OC-2026-001", "90004", "1"}};
        assertTrue(Excel.esEjemplo(new String[]{"OC-2026-001", "90004 - MEDICAL INSUMOS BTNT, S.A. DE C.V.", "1 - Proyecto_Mdf"}, oc, Set.of()));
        assertFalse(Excel.esEjemplo(new String[]{"OC-2026-001", "90005 - OTRO, S.A.", "1"}, oc, Set.of()));
    }
}
