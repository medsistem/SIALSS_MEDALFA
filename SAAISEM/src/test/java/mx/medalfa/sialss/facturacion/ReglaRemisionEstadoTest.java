/*
 * Document   : ReglaRemisionEstadoTest
 * Created on : 16/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package mx.medalfa.sialss.facturacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.medalfa.sialss.facturacion.ReglaRemision.Tipo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Estado del lote (tb_lote.F_IdEstatus) en la regla de remisión. Casos: pruebas/estado-lote/tests.json. */
class ReglaRemisionEstadoTest {

    @ParameterizedTest
    @EnumSource(value = Tipo.class, names = {"NORMAL", "PROXIMOS"})
    @DisplayName("EL-01 NORMAL y PROXIMOS: solo estados surtibles")
    void soloSurtibles(Tipo t) {
        String c = ReglaRemision.condicionLote(t, "l.");
        assertTrue(c.contains("l.F_IdEstatus IN (SELECT es.F_IdEstatus FROM tb_estatus_lote es WHERE es.F_Surtible = 1)"), c);
    }

    @Test
    @DisplayName("EL-02 CADUCADOS: surtibles y CADUCADO (2)")
    void caducados() {
        String c = ReglaRemision.condicionLote(Tipo.CADUCADOS, "l.");
        assertTrue(c.contains("es.F_Surtible = 1 OR es.F_IdEstatus = 2)"), c);
    }

    @Test
    @DisplayName("EL-03 DESTRUCCION: todo menos CUARENTENA (4) y RETIRO (22)")
    void destruccion() {
        String c = ReglaRemision.condicionLote(Tipo.DESTRUCCION, "l.");
        assertTrue(c.contains("l.F_IdEstatus NOT IN (4, 22)"), c);
        assertFalse(c.contains("F_Surtible"), c);
    }

    @ParameterizedTest
    @EnumSource(Tipo.class)
    @DisplayName("EL-04 El filtro del parámetro lleva el estado una sola vez y con su alias")
    void filtroDelParametro(Tipo t) {
        String con = ReglaRemision.ubicacion("WHERE l.F_Ubica IN ('PPC')", t);
        assertEquals(1, con.split("l\\.F_IdEstatus", -1).length - 1, con);
        String sin = ReglaRemision.ubicacion("WHERE F_Ubica IN ('PPC')", t);
        assertTrue(sin.contains(" AND F_IdEstatus "), sin);
    }

    @ParameterizedTest
    @EnumSource(Tipo.class)
    @DisplayName("EL-05 Quitar la caducidad fija no quita el estado")
    void caducidadFijaNoQuitaEstado(Tipo t) {
        String q = "SELECT 1 FROM tb_lote l " + ReglaRemision.ubicacion("WHERE l.F_Ubica IN ('PPC')", t) + " AND l.F_FecCad > CURDATE()";
        assertTrue(ReglaRemision.sinCaducidadFija(q).contains("l.F_IdEstatus"), q);
    }
}
