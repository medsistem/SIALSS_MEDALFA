/*
 * Document   : MarbeteCajasTest
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package Servlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Marbete de cajas (ServletK caso 7): el INSERT llevaba 6 valores para 12 columnas y nunca guardaba. */
class MarbeteCajasTest {

    private static final Pattern INSERT = Pattern.compile("INSERT INTO tb_marbetes_cajas \\(([^)]+)\\) VALUES \\((.+)\\)");

    @Test
    void cadaColumnaTieneSuValor() {
        Matcher m = INSERT.matcher(ServletK.INSERTA_MARBETE_CAJAS);
        assertTrue(m.matches(), "Falta la lista de columnas");
        assertEquals(m.group(1).split(",").length, m.group(2).split(",").length);
    }

    @Test
    void llenaLasColumnasObligatorias() {
        // F_NomUni, F_Folio, F_Paq, F_Cajas, F_Fecha, F_Juris, F_Muni y F_Tipo son NOT NULL sin valor por omisión.
        for (String col : new String[]{"F_NomUni", "F_Folio", "F_Paq", "F_Cajas", "F_Fecha", "F_Juris", "F_Muni", "F_Tipo"}) {
            assertTrue(ServletK.INSERTA_MARBETE_CAJAS.contains(col), col);
        }
    }

    @Test
    void usaParametrosYNoConcatena() throws Exception {
        assertEquals(3, ServletK.EXISTE_MARBETE_CAJAS.chars().filter(c -> c == '?').count());
        String codigo = Files.readString(Path.of("src/main/java/Servlet/ServletK.java"));
        assertFalse(Pattern.compile("tb_marbetes_cajas[^\"]*'\"\\s*\\+", Pattern.CASE_INSENSITIVE).matcher(codigo).find(),
                "Quedan consultas a tb_marbetes_cajas armadas con +");
    }
}
