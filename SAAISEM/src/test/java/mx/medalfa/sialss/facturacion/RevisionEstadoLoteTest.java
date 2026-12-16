/*
 * Document   : RevisionEstadoLoteTest
 * Created on : 16/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package mx.medalfa.sialss.facturacion;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import mx.medalfa.sialss.facturacion.ReglaRemision.Tipo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RevisionEstadoLoteTest {

    @Test
    @DisplayName("EL-06 Remisiones anteriores: agrega el estado sin tocar ubicación ni caducidad")
    void conEstado() {
        String u = ReglaRemision.conEstado(" WHERE F_Ubica IN ('AF')", Tipo.NORMAL);
        assertTrue(u.startsWith(" WHERE F_Ubica IN ('AF') AND F_IdEstatus IN ("), u);
        assertFalse(u.contains("F_FecCad"), u);
        assertTrue(ReglaRemision.conEstado("WHERE l.F_Ubica IN ('AF')", Tipo.NORMAL).contains("l.F_IdEstatus"));
        assertTrue(ReglaRemision.conEstado(null, Tipo.NORMAL).startsWith(" WHERE 1 = 1 AND F_IdEstatus"));
    }

    @Test
    @DisplayName("EL-07 El aviso dice clave, lote y estado; sin lotes no hay aviso")
    void mensaje() {
        assertNull(RevisionEstadoLote.mensaje(List.of()));
        assertEquals("El lote A1 de la clave 010 está en CUARENTENA. No se puede remisionar.",
                RevisionEstadoLote.mensaje(List.of(RevisionEstadoLote.texto("010", "A1", "CUARENTENA"))));
        assertTrue(RevisionEstadoLote.mensaje(Collections.nCopies(8, "x")).endsWith("x. Y 3 más. No se puede remisionar."));
    }

    @Test
    @DisplayName("EL-07 Con motivo se detiene la remisión")
    void exigir() {
        assertDoesNotThrow(() -> RevisionEstadoLote.exigir(null));
        assertThrows(RevisionEstadoLote.LoteNoSurtible.class, () -> RevisionEstadoLote.exigir("x"));
    }
}
