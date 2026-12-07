/*
 * Document   : ReglaRemisionTest
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.facturacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.medalfa.sialss.facturacion.ReglaRemision.Tipo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReglaRemisionTest {

    @ParameterizedTest(name = "\"{0}\" → {1}")
    @CsvSource({"NORMAL, NORMAL", "caducados, CADUCADOS", "PROXIMOS, PROXIMOS", "DESTRUCCION, DESTRUCCION", "'', NORMAL", "otro, NORMAL"})
    @DisplayName("El tipo guardado se lee sin importar mayúsculas; vacío o desconocido es NORMAL")
    void tipo(String valor, Tipo esperado) {
        assertEquals(esperado, Tipo.de(valor));
    }

    @Test
    @DisplayName("Caducidad de cada tipo")
    void caducidad() {
        assertEquals("(l.F_FecCad > DATE_ADD(CURDATE(), INTERVAL 3 MONTH))", ReglaRemision.caducidad(Tipo.NORMAL, "l."));
        assertEquals("(F_FecCad <= DATE_ADD(CURDATE(), INTERVAL 7 DAY))", ReglaRemision.caducidad(Tipo.CADUCADOS, ""));
        assertEquals("(F_FecCad BETWEEN DATE_ADD(CURDATE(), INTERVAL 1 DAY) AND DATE_ADD(CURDATE(), INTERVAL 3 MONTH))",
                ReglaRemision.caducidad(Tipo.PROXIMOS, null));
        assertEquals("(1 = 1)", ReglaRemision.caducidad(Tipo.DESTRUCCION, "L."));
    }

    @Test
    @DisplayName("Normal, caducados y próximos conservan la ubicación del parámetro y excluyen destrucción")
    void ubicacionConParametro() {
        String u = ReglaRemision.ubicacion("WHERE l.F_Ubica IN ('PPC')", Tipo.PROXIMOS);
        assertTrue(u.contains("WHERE l.F_Ubica IN ('PPC') AND l.F_Ubica NOT IN (SELECT"), u);
        assertTrue(u.contains("(l.F_FecCad BETWEEN"), u);
        assertTrue(ReglaRemision.ubicacion("", Tipo.NORMAL).startsWith(" WHERE 1 = 1 AND F_Ubica NOT IN"));
    }

    @Test
    @DisplayName("Destrucción cambia la ubicación del parámetro por las de destrucción, sin fecha")
    void ubicacionDestruccion() {
        String u = ReglaRemision.ubicacion("WHERE F_Ubica IN ('PPC')", Tipo.DESTRUCCION);
        assertFalse(u.contains("PPC"), u);
        assertFalse(u.contains("F_FecCad"), u);
        assertTrue(u.contains("F_Ubica IN (SELECT ud.F_ClaUbi"), u);
    }

    @Test
    @DisplayName("Se quitan las caducidades escritas a mano y se conservan las demás condiciones")
    void sinCaducidadFija() {
        String sql = "SELECT 1 FROM tb_lote L WHERE x AND L.F_ClaPro=? AND L.F_FecCad >= curdate() HAVING EXILOT>0"
                + " UNION SELECT 1 FROM tb_lote WHERE y AND F_FecCad < CURDATE() GROUP BY F_ClaPro"
                + " UNION SELECT 1 FROM tb_lote WHERE z AND F_FecCad > CURDATE()+7 GROUP BY F_ClaPro"
                + " UNION SELECT 1 FROM tb_lote l WHERE w AND F_FecCad >= DATE_ADD(curdate(),INTERVAL 30 DAY) AND F_ExiLot > 0"
                + " UNION SELECT 1 FROM tb_lote L WHERE v AND L.F_ClaPro=? AND TIMESTAMPDIFF(MONTH, DATE_SUB(curdate(),INTERVAL DAYOFMONTH(curdate())- 1 DAY), F_FecCad) > 1 ORDER BY 1";
        String limpio = ReglaRemision.sinCaducidadFija(sql);
        assertFalse(limpio.matches("(?is).*AND\\s+(\\w+\\.)?F_FecCad\\s*[<>].*"), limpio);
        assertFalse(limpio.contains("TIMESTAMPDIFF"), limpio);
        assertTrue(limpio.contains("L.F_ClaPro=? HAVING EXILOT>0"), limpio);
        assertTrue(limpio.contains("w AND F_ExiLot > 0"), limpio);
    }

    @ParameterizedTest
    @CsvSource({"NORMAL", "CADUCADOS", "PROXIMOS", "DESTRUCCION"})
    @DisplayName("Quitar las caducidades fijas nunca quita la regla del tipo")
    void reglaSobreviveALimpieza(Tipo t) {
        String u = ReglaRemision.ubicacion("WHERE F_Ubica IN ('PPC')", t);
        String sql = "SELECT 1 FROM tb_lote L " + u + " AND L.F_ExiLot>0 AND L.F_FecCad >= curdate() ORDER BY 1";
        String limpio = ReglaRemision.sinCaducidadFija(sql);
        assertTrue(limpio.contains(ReglaRemision.condicionLote(t, "")), limpio);
        assertFalse(limpio.contains("L.F_FecCad >= curdate()"), limpio);
    }

    @Test
    @DisplayName("No toca la caducidad que solo se calcula (SUM(IF(F_FecCad <= ...))) ni la igualdad F_FecCad = ?")
    void respetaCalculos() {
        String sql = "SELECT SUM(IF(F_FecCad <= DATE_ADD(curdate(),INTERVAL 180 DAY),1,0)) FROM tb_lote WHERE a AND F_FecCad = ?";
        assertEquals(sql, ReglaRemision.sinCaducidadFija(sql));
    }
}
