/*
 * Document   : InsertsModificarFolioTest
 * Created on : 16/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package ModificarFolio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Modificar Folio fallaba al agregar columnas a tb_lote porque sus INSERT no decían a qué columnas iban. */
class InsertsModificarFolioTest {

    private static final Pattern INSERT = Pattern.compile("INSERT INTO \\w+ \\(([^)]+)\\) VALUES \\((.+)\\);");

    @ParameterizedTest
    @ValueSource(strings = {ModificarFolio.INSERTA_LOTE, ModificarFolio.INSERTA_MOVIMIENTO, ModificarFolio.INSERTA_ABASTO})
    void cadaColumnaTieneSuValor(String sql) {
        Matcher m = INSERT.matcher(sql);
        assertTrue(m.matches(), "Falta la lista de columnas: " + sql);
        assertEquals(m.group(1).split(",").length, m.group(2).split(",").length, sql);
    }

    @Test
    void noQuedanInsertSinColumnas() throws Exception {
        String codigo = Files.readString(Path.of("src/main/java/ModificarFolio/ModificarFolio.java"))
                .replaceAll("(?s)/\\*.*?\\*/", "");
        assertFalse(Pattern.compile("INSERT\\s+(INTO\\s+)?\\w+\\s+VALUES", Pattern.CASE_INSENSITIVE).matcher(codigo).find());
    }
}
